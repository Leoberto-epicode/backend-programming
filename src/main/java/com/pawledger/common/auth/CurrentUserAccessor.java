package com.pawledger.common.auth;

/**
 * Reads the authenticated user id for the current request.
 */
public interface CurrentUserAccessor {

    /**
     * Returns the authenticated user id.
     *
     * @return user identifier
     */
    long requireUserId();
}
