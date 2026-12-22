package com.pawledger.user;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.config.AppProperties;
import com.pawledger.user.UserModels.ChangePasswordRequest;
import com.pawledger.user.UserModels.CreateUserRequest;
import com.pawledger.user.UserModels.UpdateEnabledRequest;
import com.pawledger.user.UserModels.UpdateProfileRequest;
import com.pawledger.user.UserModels.UpdateRolesRequest;
import com.pawledger.user.UserModels.UserResponse;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * User administration, profile updates, and profile images.
 */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final VeterinarianProfileRepository veterinarianProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AccessRules accessRules;
    private final com.pawledger.validation.InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final Clock clock;
    private final AppProperties properties;
    private final ProfileImageStorage storage;
    private final ImageSignatures imageSignatures;
    private final PageRequestFactory pageRequestFactory;

    /**
     * Creates the service.
     *
     * @param userRepository user repository
     * @param roleRepository role repository
     * @param veterinarianProfileRepository veterinarian repository
     * @param refreshTokenRepository refresh token repository
     * @param passwordEncoder password encoder
     * @param userMapper user mapper
     * @param accessRules role checks
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param clock clock
     * @param properties application properties
     * @param storage image storage
     * @param imageSignatures image signatures
     * @param pageRequestFactory page factory
     */
    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            VeterinarianProfileRepository veterinarianProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            AccessRules accessRules,
            com.pawledger.validation.InputConstraints constraints,
            TextNormalizer textNormalizer,
            Clock clock,
            AppProperties properties,
            ProfileImageStorage storage,
            ImageSignatures imageSignatures,
            PageRequestFactory pageRequestFactory
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.veterinarianProfileRepository = veterinarianProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.accessRules = accessRules;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.clock = clock;
        this.properties = properties;
        this.storage = storage;
        this.imageSignatures = imageSignatures;
        this.pageRequestFactory = pageRequestFactory;
    }

    /**
     * Creates the first administrator when bootstrap is enabled and the email is new.
     *
     * @param email administrator email
     * @param password administrator password
     * @param firstName given name
     * @param lastName family name
     * @param phone phone
     */
    @Transactional
    public void bootstrapAdmin(String email, String password, String firstName, String lastName, String phone) {
        String normalizedEmail = textNormalizer.email(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            log.info("event=bootstrap_skipped");
            return;
        }
        User user = new User(
                normalizedEmail,
                passwordEncoder.encode(password),
                textNormalizer.collapse(firstName),
                textNormalizer.collapse(lastName),
                textNormalizer.blankToNull(phone),
                clock.instant()
        );
        user.replaceRoles(Set.of(requireRole(RoleName.ADMIN)));
        userRepository.save(user);
        log.info("event=bootstrap_created userId={}", user.getId());
    }

    /**
     * Creates a user as an administrator.
     *
     * @param actorId caller id
     * @param request creation payload
     * @return created user
     */
    @Transactional
    public UserResponse createByAdmin(long actorId, CreateUserRequest request) {
        accessRules.requireAdmin(requireUser(actorId));
        String email = textNormalizer.email(request.email());
        String firstName = textNormalizer.collapse(request.firstName());
        String lastName = textNormalizer.collapse(request.lastName());
        String phone = textNormalizer.blankToNull(request.phone());
        List<FieldViolation> violations = new ArrayList<>();
        constraints.email("email", email, violations);
        constraints.password("password", request.password(), violations);
        constraints.personName("firstName", firstName, violations);
        constraints.personName("lastName", lastName, violations);
        constraints.phone("phone", phone, violations);
        requireRolesPresent(request.roles(), violations);
        constraints.finish(violations);
        if (userRepository.existsByEmail(email)) {
            log.warn("event=email_already_used");
            throw ApiException.conflict(ErrorCode.EMAIL_ALREADY_USED);
        }
        User user = new User(email, passwordEncoder.encode(request.password()), firstName, lastName, phone, clock.instant());
        user.replaceRoles(resolveRoles(request.roles()));
        userRepository.save(user);
        syncVeterinarian(user, request.roles(), request.licenseNumber(), request.specialization());
        log.info("event=user_created userId={} roleCount={}", user.getId(), request.roles().size());
        return present(user, true);
    }

    /**
     * Returns the caller's profile.
     *
     * @param actorId caller id
     * @return profile
     */
    @Transactional(readOnly = true)
    public UserResponse getSelf(long actorId) {
        return present(requireUser(actorId), true);
    }

    /**
     * Returns a user. Administrators can read anyone. Other users can read themselves.
     *
     * @param actorId caller id
     * @param userId target id
     * @return profile
     */
    @Transactional(readOnly = true)
    public UserResponse getById(long actorId, long userId) {
        User actor = requireUser(actorId);
        if (!actor.getId().equals(userId) && !accessRules.isAdmin(actor)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        return present(requireUser(userId), true);
    }

    /**
     * Lists users for an administrator.
     *
     * @param actorId caller id
     * @param role optional role filter
     * @param enabled optional enabled filter
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(
            long actorId,
            RoleName role,
            Boolean enabled,
            Integer page,
            Integer size,
            String sort,
            String direction
    ) {
        accessRules.requireAdmin(requireUser(actorId));
        Pageable pageable = page(properties.sorting().users(), page, size, sort, direction);
        Page<User> result = userRepository.findAll(UserSpecifications.matching(role, enabled), pageable);
        List<UserResponse> items = new ArrayList<>();
        for (User user : result.getContent()) {
            items.add(userMapper.toResponse(user, null));
        }
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    /**
     * Updates the caller's profile.
     *
     * @param actorId caller id
     * @param request fields to change
     * @return updated profile
     */
    @Transactional
    public UserResponse updateSelf(long actorId, UpdateProfileRequest request) {
        User user = requireUser(actorId);
        String email = user.getEmail();
        String firstName = user.getFirstName();
        String lastName = user.getLastName();
        String phone = user.getPhone();
        List<FieldViolation> violations = new ArrayList<>();
        if (request.email() != null) {
            email = textNormalizer.email(request.email());
            constraints.email("email", email, violations);
        }
        if (request.firstName() != null) {
            firstName = textNormalizer.collapse(request.firstName());
            constraints.personName("firstName", firstName, violations);
        }
        if (request.lastName() != null) {
            lastName = textNormalizer.collapse(request.lastName());
            constraints.personName("lastName", lastName, violations);
        }
        if (request.phone() != null) {
            phone = textNormalizer.blankToNull(request.phone());
            constraints.phone("phone", phone, violations);
        }
        constraints.finish(violations);
        if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
            log.warn("event=email_already_used userId={}", user.getId());
            throw ApiException.conflict(ErrorCode.EMAIL_ALREADY_USED);
        }
        user.updateProfile(email, firstName, lastName, phone);
        log.info("event=profile_updated userId={}", user.getId());
        return present(user, true);
    }

    /**
     * Changes the caller's password and revokes active refresh tokens.
     *
     * @param actorId caller id
     * @param request password payload
     */
    @Transactional
    public void changePassword(long actorId, ChangePasswordRequest request) {
        User user = requireUser(actorId);
        List<FieldViolation> violations = new ArrayList<>();
        if (request.currentPassword() == null || request.currentPassword().isBlank()) {
            violations.add(new FieldViolation("currentPassword", ErrorCode.REQUIRED));
        }
        constraints.password("newPassword", request.newPassword(), violations);
        constraints.finish(violations);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            log.warn("event=password_change_rejected userId={}", user.getId());
            throw ApiException.unauthorized(ErrorCode.AUTH_FAILED);
        }
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        refreshTokenRepository.revokeActiveByUserId(user.getId());
        log.info("event=password_changed userId={}", user.getId());
    }

    /**
     * Enables or disables an account.
     *
     * @param actorId caller id
     * @param userId target id
     * @param request desired state
     * @return updated profile
     */
    @Transactional
    public UserResponse updateEnabled(long actorId, long userId, UpdateEnabledRequest request) {
        User actor = requireUser(actorId);
        accessRules.requireAdmin(actor);
        if (request.enabled() == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("enabled", ErrorCode.REQUIRED)));
        }
        User target = requireUser(userId);
        if (actor.getId().equals(target.getId()) && !request.enabled()) {
            throw ApiException.conflict(ErrorCode.CANNOT_DISABLE_SELF);
        }
        if (!request.enabled()) {
            assertKeepsAdmin(target, roleNames(target), false);
        }
        target.setEnabled(request.enabled());
        if (!request.enabled()) {
            refreshTokenRepository.revokeActiveByUserId(target.getId());
        }
        log.info("event=user_enabled_changed userId={} enabled={}", target.getId(), request.enabled());
        return present(target, true);
    }

    /**
     * Replaces the roles of a user.
     *
     * @param actorId caller id
     * @param userId target id
     * @param request role payload
     * @return updated profile
     */
    @Transactional
    public UserResponse updateRoles(long actorId, long userId, UpdateRolesRequest request) {
        accessRules.requireAdmin(requireUser(actorId));
        List<FieldViolation> violations = new ArrayList<>();
        requireRolesPresent(request.roles(), violations);
        constraints.finish(violations);
        User target = requireUser(userId);
        assertKeepsAdmin(target, request.roles(), target.isEnabled());
        target.replaceRoles(resolveRoles(request.roles()));
        syncVeterinarian(target, request.roles(), request.licenseNumber(), request.specialization());
        log.info("event=roles_updated userId={} roleCount={}", target.getId(), request.roles().size());
        return present(target, true);
    }

    /**
     * Replaces the caller's profile image.
     *
     * @param actorId caller id
     * @param payload image
     * @return updated profile
     */
    @Transactional
    public UserResponse replaceProfileImage(long actorId, ImagePayload payload) {
        User user = requireUser(actorId);
        requireImage(payload);
        String previous = user.getProfileImageKey();
        StoredImage stored = storage.store(payload);
        user.changeProfileImage(stored.key(), normalizeContentType(payload.contentType()));
        if (previous != null) {
            storage.delete(previous);
        }
        log.info("event=profile_image_replaced userId={} bytes={}", user.getId(), payload.bytes().length);
        return present(user, true);
    }

    /**
     * Returns a profile image for the owner or an administrator.
     *
     * @param actorId caller id
     * @param userId target id
     * @return image
     */
    @Transactional(readOnly = true)
    public LoadedImage getProfileImage(long actorId, long userId) {
        User actor = requireUser(actorId);
        if (!actor.getId().equals(userId) && !accessRules.isAdmin(actor)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        User target = requireUser(userId);
        if (target.getProfileImageKey() == null || target.getProfileImageContentType() == null) {
            throw ApiException.notFound(ErrorCode.PROFILE_IMAGE_NOT_FOUND);
        }
        if (!properties.storage().allowedContentTypes().contains(target.getProfileImageContentType())) {
            throw ApiException.notFound(ErrorCode.PROFILE_IMAGE_NOT_FOUND);
        }
        byte[] bytes = storage.read(target.getProfileImageKey());
        log.info("event=profile_image_read userId={} bytes={}", target.getId(), bytes.length);
        return new LoadedImage(target.getProfileImageContentType(), bytes);
    }

    /**
     * Loads a user with roles or throws not found.
     *
     * @param userId user id
     * @return user
     */
    public User requireUser(long userId) {
        return userRepository.findWithRolesById(userId).orElseThrow(() -> ApiException.notFound(ErrorCode.USER_NOT_FOUND));
    }

    private UserResponse present(User user, boolean includeProfile) {
        VeterinarianProfile profile = null;
        if (includeProfile && user.hasRole(RoleName.VETERINARIAN)) {
            profile = veterinarianProfileRepository.findById(user.getId()).orElse(null);
        }
        return userMapper.toResponse(user, profile);
    }

    private void requireImage(ImagePayload payload) {
        if (payload == null || payload.bytes() == null || payload.bytes().length == 0) {
            throw ApiException.badRequest(ErrorCode.EMPTY_FILE);
        }
        if (payload.bytes().length > properties.storage().maxBytes()) {
            throw ApiException.badRequest(ErrorCode.FILE_TOO_LARGE);
        }
        String contentType = normalizeContentType(payload.contentType());
        if (!properties.storage().allowedContentTypes().contains(contentType)) {
            throw ApiException.badRequest(ErrorCode.UNSUPPORTED_FILE_TYPE);
        }
        if (!imageSignatures.matches(contentType, payload.bytes())) {
            throw ApiException.badRequest(ErrorCode.UNSUPPORTED_FILE_TYPE);
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        return contentType.toLowerCase(Locale.ROOT);
    }

    private void requireRolesPresent(Set<RoleName> roles, List<FieldViolation> violations) {
        if (roles == null || roles.isEmpty()) {
            violations.add(new FieldViolation("roles", ErrorCode.ROLE_REQUIRED));
        }
    }

    private Set<Role> resolveRoles(Set<RoleName> names) {
        Set<Role> roles = new HashSet<>();
        for (RoleName name : names) {
            roles.add(requireRole(name));
        }
        return roles;
    }

    private Role requireRole(RoleName name) {
        return roleRepository.findByName(name).orElseThrow(() -> ApiException.internal(ErrorCode.ROLE_NOT_FOUND));
    }

    private Set<RoleName> roleNames(User user) {
        Set<RoleName> names = new HashSet<>();
        for (Role role : user.getRoles()) {
            names.add(role.getName());
        }
        return names;
    }

    private void assertKeepsAdmin(User target, Set<RoleName> newRoles, boolean newEnabled) {
        boolean currentlyAdmin = target.hasRole(RoleName.ADMIN) && target.isEnabled();
        boolean stillAdmin = newRoles.contains(RoleName.ADMIN) && newEnabled;
        if (!currentlyAdmin || stillAdmin) {
            return;
        }
        if (userRepository.countEnabledWithRole(RoleName.ADMIN) <= 1) {
            throw ApiException.conflict(ErrorCode.LAST_ADMIN);
        }
    }

    private void syncVeterinarian(User user, Set<RoleName> roles, String license, String specialization) {
        if (!roles.contains(RoleName.VETERINARIAN)) {
            if (veterinarianProfileRepository.existsById(user.getId())) {
                veterinarianProfileRepository.deleteById(user.getId());
            }
            return;
        }
        String normalizedLicense = textNormalizer.blankToNull(license);
        String normalizedSpecialization = textNormalizer.collapse(specialization);
        List<FieldViolation> violations = new ArrayList<>();
        constraints.freeText("licenseNumber", normalizedLicense, true, constraints.input().licenseMaxLength(), violations);
        constraints.freeText("specialization", normalizedSpecialization, true, constraints.input().specializationMaxLength(), violations);
        constraints.finish(violations);
        VeterinarianProfile existing = veterinarianProfileRepository.findById(user.getId()).orElse(null);
        if (existing == null) {
            if (veterinarianProfileRepository.existsByLicenseNumber(normalizedLicense)) {
                throw ApiException.conflict(ErrorCode.LICENSE_IN_USE);
            }
            veterinarianProfileRepository.save(new VeterinarianProfile(user.getId(), normalizedLicense, normalizedSpecialization));
            return;
        }
        if (!existing.getLicenseNumber().equals(normalizedLicense)
                && veterinarianProfileRepository.existsByLicenseNumber(normalizedLicense)) {
            throw ApiException.conflict(ErrorCode.LICENSE_IN_USE);
        }
        existing.update(normalizedLicense, normalizedSpecialization);
    }

    private Pageable page(AppProperties.ResourceSort sort, Integer page, Integer size, String sortField, String direction) {
        return pageRequestFactory.create(
                page,
                size,
                properties.pagination().defaultPage(),
                properties.pagination().defaultSize(),
                properties.pagination().maxSize(),
                sortField,
                direction,
                Set.copyOf(sort.allowed()),
                sort.defaultField(),
                properties.pagination().defaultDirection()
        );
    }
}
