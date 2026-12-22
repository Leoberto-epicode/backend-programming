package com.pawledger.security;

import java.time.Instant;

/**
 * Verified access-token claims used to load the user.
 *
 * @param userId subject user id
 * @param expiresAt expiration instant
 */
public record AccessTokenClaims(long userId, Instant expiresAt) {
}
