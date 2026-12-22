package com.pawledger.user;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * User and authentication payloads.
 */
public final class UserModels {

    private UserModels() {
    }

    /**
     * Owner registration.
     *
     * @param email email
     * @param password password
     * @param firstName given name
     * @param lastName family name
     * @param phone phone
     */
    public record RegisterRequest(String email, String password, String firstName, String lastName, String phone) {
    }

    /**
     * Login payload.
     *
     * @param email email
     * @param password password
     */
    public record LoginRequest(String email, String password) {
    }

    /**
     * Refresh payload.
     *
     * @param refreshToken raw refresh token
     */
    public record RefreshRequest(String refreshToken) {
    }

    /**
     * Logout payload.
     *
     * @param refreshToken raw refresh token
     */
    public record LogoutRequest(String refreshToken) {
    }

    /**
     * Issued session.
     *
     * @param tokenType token type
     * @param accessToken access token
     * @param refreshToken refresh token
     * @param expiresInSeconds access token lifetime
     * @param userId user id
     * @param roles role names
     */
    public record AuthResponse(
            String tokenType,
            String accessToken,
            String refreshToken,
            long expiresInSeconds,
            long userId,
            List<String> roles
    ) {
    }

    /**
     * Administrator user creation.
     *
     * @param email email
     * @param password password
     * @param firstName given name
     * @param lastName family name
     * @param phone phone
     * @param roles roles
     * @param licenseNumber veterinarian license, when applicable
     * @param specialization veterinarian specialization, when applicable
     */
    public record CreateUserRequest(
            String email,
            String password,
            String firstName,
            String lastName,
            String phone,
            Set<RoleName> roles,
            String licenseNumber,
            String specialization
    ) {
    }

    /**
     * Profile update. Null fields are left unchanged.
     *
     * @param email email
     * @param firstName given name
     * @param lastName family name
     * @param phone phone
     */
    public record UpdateProfileRequest(String email, String firstName, String lastName, String phone) {
    }

    /**
     * Password change.
     *
     * @param currentPassword current password
     * @param newPassword new password
     */
    public record ChangePasswordRequest(String currentPassword, String newPassword) {
    }

    /**
     * Account state change.
     *
     * @param enabled desired state
     */
    public record UpdateEnabledRequest(Boolean enabled) {
    }

    /**
     * Role replacement.
     *
     * @param roles new roles
     * @param licenseNumber veterinarian license, when applicable
     * @param specialization veterinarian specialization, when applicable
     */
    public record UpdateRolesRequest(Set<RoleName> roles, String licenseNumber, String specialization) {
    }

    /**
     * Public user view. License fields are present only for a veterinarian profile that was loaded.
     *
     * @param id user id
     * @param email email
     * @param firstName given name
     * @param lastName family name
     * @param phone phone
     * @param registeredAt registration instant
     * @param enabled whether the account can authenticate
     * @param roles role names
     * @param profileImagePresent whether a profile image is stored
     * @param licenseNumber license, or null
     * @param specialization specialization, or null
     */
    public record UserResponse(
            Long id,
            String email,
            String firstName,
            String lastName,
            String phone,
            Instant registeredAt,
            boolean enabled,
            List<String> roles,
            boolean profileImagePresent,
            String licenseNumber,
            String specialization
    ) {
    }
}
