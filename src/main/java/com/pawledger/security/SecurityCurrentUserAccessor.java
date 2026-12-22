package com.pawledger.security;

import com.pawledger.common.auth.AuthPrincipal;
import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Reads the current user id from the security context.
 */
@Component
public final class SecurityCurrentUserAccessor implements CurrentUserAccessor {

    /**
     * Creates the accessor.
     */
    public SecurityCurrentUserAccessor() {
    }

    /**
     * Returns the authenticated user id.
     *
     * @return user identifier
     */
    @Override
    public long requireUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthPrincipal principal)) {
            throw ApiException.unauthorized(ErrorCode.UNAUTHENTICATED);
        }
        return principal.userId();
    }
}
