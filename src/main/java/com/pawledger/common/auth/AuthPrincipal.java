package com.pawledger.common.auth;

import java.util.Set;

/**
 * Authenticated identity stored in the security context.
 *
 * <p>The principal keeps the user id and role names. Email and secrets stay out of the context.
 *
 * @param userId persistent user identifier
 * @param roles role names loaded from the database for this request
 */
public record AuthPrincipal(long userId, Set<String> roles) {
}
