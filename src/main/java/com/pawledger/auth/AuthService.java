package com.pawledger.auth;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.security.DummyPasswordHash;
import com.pawledger.security.TokenHasher;
import com.pawledger.user.RefreshToken;
import com.pawledger.user.RefreshTokenRepository;
import com.pawledger.user.RoleName;
import com.pawledger.user.RoleRepository;
import com.pawledger.user.User;
import com.pawledger.user.UserModels.AuthResponse;
import com.pawledger.user.UserModels.LoginRequest;
import com.pawledger.user.UserModels.LogoutRequest;
import com.pawledger.user.UserModels.RefreshRequest;
import com.pawledger.user.UserModels.RegisterRequest;
import com.pawledger.user.UserRepository;
import com.pawledger.validation.InputConstraints;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration, login, refresh rotation, and logout.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final DummyPasswordHash dummyPasswordHash;
    private final TokenHasher tokenHasher;
    private final SessionIssuer sessionIssuer;
    private final InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param userRepository user repository
     * @param roleRepository role repository
     * @param refreshTokenRepository refresh token repository
     * @param passwordEncoder password encoder
     * @param dummyPasswordHash hash used for unknown emails
     * @param tokenHasher refresh token hasher
     * @param sessionIssuer session issuer
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param clock clock
     */
    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            DummyPasswordHash dummyPasswordHash,
            TokenHasher tokenHasher,
            SessionIssuer sessionIssuer,
            InputConstraints constraints,
            TextNormalizer textNormalizer,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = dummyPasswordHash;
        this.tokenHasher = tokenHasher;
        this.sessionIssuer = sessionIssuer;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.clock = clock;
    }

    /**
     * Registers a pet owner and issues a session.
     *
     * @param request registration payload
     * @return session
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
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
        constraints.finish(violations);
        if (userRepository.existsByEmail(email)) {
            log.warn("event=email_already_used");
            throw ApiException.conflict(ErrorCode.EMAIL_ALREADY_USED);
        }
        User user = new User(email, passwordEncoder.encode(request.password()), firstName, lastName, phone, clock.instant());
        user.replaceRoles(Set.of(requireOwnerRole()));
        userRepository.save(user);
        log.info("event=user_registered userId={} role={}", user.getId(), RoleName.PET_OWNER.name());
        return sessionIssuer.issue(user);
    }

    /**
     * Authenticates a user.
     *
     * <p>Unknown emails and wrong passwords return the same error. The email is not logged.
     *
     * @param request login payload
     * @return session
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = textNormalizer.email(request.email());
        List<FieldViolation> violations = new ArrayList<>();
        constraints.email("email", email, violations);
        constraints.password("password", request.password(), violations);
        constraints.finish(violations);
        User user = userRepository.findWithRolesByEmail(email).orElse(null);
        String hash = user == null ? dummyPasswordHash.value() : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !user.isEnabled() || !matches) {
            log.warn("event=login_failed");
            throw ApiException.unauthorized(ErrorCode.AUTH_FAILED);
        }
        log.info("event=login_succeeded userId={}", user.getId());
        return sessionIssuer.issue(user);
    }

    /**
     * Rotates a refresh token.
     *
     * <p>A revoked token is treated as reuse: remaining active tokens for that user are revoked.
     *
     * @param request refresh payload
     * @return new session
     */
    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String raw = textNormalizer.blankToNull(request.refreshToken());
        if (raw == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("refreshToken", ErrorCode.REQUIRED)));
        }
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHasher.hash(raw)).orElse(null);
        if (stored == null) {
            log.warn("event=refresh_rejected");
            throw ApiException.unauthorized(ErrorCode.TOKEN_INVALID);
        }
        if (stored.isRevoked()) {
            refreshTokenRepository.revokeActiveByUserId(stored.getUser().getId());
            log.warn("event=refresh_reuse userId={}", stored.getUser().getId());
            throw ApiException.unauthorized(ErrorCode.TOKEN_INVALID);
        }
        if (!stored.getExpiresAt().isAfter(clock.instant())) {
            log.warn("event=refresh_expired userId={}", stored.getUser().getId());
            throw ApiException.unauthorized(ErrorCode.TOKEN_EXPIRED);
        }
        stored.revoke();
        User user = userRepository.findWithRolesById(stored.getUser().getId())
                .orElseThrow(() -> ApiException.unauthorized(ErrorCode.TOKEN_INVALID));
        if (!user.isEnabled()) {
            log.warn("event=refresh_disabled userId={}", user.getId());
            throw ApiException.unauthorized(ErrorCode.AUTH_FAILED);
        }
        log.info("event=refresh_rotated userId={}", user.getId());
        return sessionIssuer.issue(user);
    }

    /**
     * Revokes a refresh token. An unknown token is ignored.
     *
     * @param request logout payload
     */
    @Transactional
    public void logout(LogoutRequest request) {
        String raw = textNormalizer.blankToNull(request.refreshToken());
        if (raw == null) {
            throw ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("refreshToken", ErrorCode.REQUIRED)));
        }
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHasher.hash(raw)).orElse(null);
        if (stored == null) {
            log.info("event=logout_unknown");
            return;
        }
        stored.revoke();
        log.info("event=logout userId={}", stored.getUser().getId());
    }

    private com.pawledger.user.Role requireOwnerRole() {
        return roleRepository.findByName(RoleName.PET_OWNER).orElseThrow(() -> ApiException.internal(ErrorCode.ROLE_NOT_FOUND));
    }
}
