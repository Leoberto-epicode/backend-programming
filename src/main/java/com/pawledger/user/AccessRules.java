package com.pawledger.user;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import org.springframework.stereotype.Component;

/**
 * Shared role checks.
 */
@Component
public final class AccessRules {

    /**
     * Creates the rules.
     */
    public AccessRules() {
    }

    /**
     * Returns whether the user has a role.
     *
     * @param user account
     * @param role role
     * @return true when the role is present
     */
    public boolean hasRole(User user, RoleName role) {
        return user.hasRole(role);
    }

    /**
     * Returns whether the user is an administrator.
     *
     * @param user account
     * @return true when the user is an administrator
     */
    public boolean isAdmin(User user) {
        return hasRole(user, RoleName.ADMIN);
    }

    /**
     * Rejects the caller when they are not an administrator.
     *
     * @param user account
     */
    public void requireAdmin(User user) {
        if (isAdmin(user)) {
            return;
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }
}
