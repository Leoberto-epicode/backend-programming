package com.pawledger.user;

import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.config.ApiPaths;
import com.pawledger.user.UserModels.ChangePasswordRequest;
import com.pawledger.user.UserModels.CreateUserRequest;
import com.pawledger.user.UserModels.UpdateEnabledRequest;
import com.pawledger.user.UserModels.UpdateProfileRequest;
import com.pawledger.user.UserModels.UpdateRolesRequest;
import com.pawledger.user.UserModels.UserResponse;
import com.pawledger.web.Responses;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * User profile and administration endpoints.
 */
@RestController
public class UserController {

    private final UserService userService;
    private final CurrentUserAccessor currentUserAccessor;
    private final Responses responses;

    /**
     * Creates the controller.
     *
     * @param userService user service
     * @param currentUserAccessor current user accessor
     * @param responses response helper
     */
    public UserController(UserService userService, CurrentUserAccessor currentUserAccessor, Responses responses) {
        this.userService = userService;
        this.currentUserAccessor = currentUserAccessor;
        this.responses = responses;
    }

    /**
     * Returns the current user.
     *
     * @return profile
     */
    @GetMapping(ApiPaths.ME)
    public UserResponse me() {
        return userService.getSelf(currentUserAccessor.requireUserId());
    }

    /**
     * Updates the current user.
     *
     * @param request profile fields
     * @return profile
     */
    @PatchMapping(ApiPaths.ME)
    public UserResponse updateMe(@RequestBody UpdateProfileRequest request) {
        return userService.updateSelf(currentUserAccessor.requireUserId(), request);
    }

    /**
     * Changes the current user's password.
     *
     * @param request password fields
     */
    @PutMapping(ApiPaths.ME_PASSWORD)
    public void changePassword(@RequestBody ChangePasswordRequest request) {
        userService.changePassword(currentUserAccessor.requireUserId(), request);
    }

    /**
     * Replaces the current user's profile image.
     *
     * @param file uploaded file
     * @return profile
     */
    @PutMapping(value = ApiPaths.ME_PROFILE_IMAGE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse replaceImage(@RequestPart("file") MultipartFile file) {
        return userService.replaceProfileImage(currentUserAccessor.requireUserId(), toPayload(file));
    }

    /**
     * Returns the current user's profile image.
     *
     * @return image bytes
     */
    @GetMapping(ApiPaths.ME_PROFILE_IMAGE)
    public ResponseEntity<byte[]> myImage() {
        long userId = currentUserAccessor.requireUserId();
        return bytes(userService.getProfileImage(userId, userId));
    }

    /**
     * Lists users.
     *
     * @param role optional role
     * @param enabled optional enabled flag
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @GetMapping(ApiPaths.USERS)
    @PreAuthorize("hasAuthority('ADMIN')")
    public PageResponse<UserResponse> list(
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return userService.list(currentUserAccessor.requireUserId(), role, enabled, page, size, sort, direction);
    }

    /**
     * Creates a user.
     *
     * @param request creation payload
     * @return created user
     */
    @PostMapping(ApiPaths.USERS)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<UserResponse> create(@RequestBody CreateUserRequest request) {
        UserResponse created = userService.createByAdmin(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.USERS, created.id(), created);
    }

    /**
     * Returns one user.
     *
     * @param id user id
     * @return profile
     */
    @GetMapping(ApiPaths.USERS + "/{id}")
    public UserResponse get(@PathVariable long id) {
        return userService.getById(currentUserAccessor.requireUserId(), id);
    }

    /**
     * Returns one user's profile image.
     *
     * @param id user id
     * @return image bytes
     */
    @GetMapping(ApiPaths.USERS + "/{id}/profile-image")
    public ResponseEntity<byte[]> image(@PathVariable long id) {
        return bytes(userService.getProfileImage(currentUserAccessor.requireUserId(), id));
    }

    /**
     * Enables or disables a user.
     *
     * @param id user id
     * @param request desired state
     * @return profile
     */
    @PatchMapping(ApiPaths.USERS + "/{id}/enabled")
    @PreAuthorize("hasAuthority('ADMIN')")
    public UserResponse updateEnabled(@PathVariable long id, @RequestBody UpdateEnabledRequest request) {
        return userService.updateEnabled(currentUserAccessor.requireUserId(), id, request);
    }

    /**
     * Replaces a user's roles.
     *
     * @param id user id
     * @param request role payload
     * @return profile
     */
    @PutMapping(ApiPaths.USERS + "/{id}/roles")
    @PreAuthorize("hasAuthority('ADMIN')")
    public UserResponse updateRoles(@PathVariable long id, @RequestBody UpdateRolesRequest request) {
        return userService.updateRoles(currentUserAccessor.requireUserId(), id, request);
    }

    private ResponseEntity<byte[]> bytes(LoadedImage image) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.contentType())).body(image.bytes());
    }

    private ImagePayload toPayload(MultipartFile file) {
        try {
            return new ImagePayload(file.getContentType(), file.getBytes());
        } catch (java.io.IOException ex) {
            throw com.pawledger.common.error.ApiException.badRequest(com.pawledger.common.error.ErrorCode.EMPTY_FILE);
        }
    }
}
