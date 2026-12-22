package com.pawledger.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Refresh-token persistence.
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * Finds a token by its digest.
     *
     * @param tokenHash hex digest
     * @return token, or empty
     */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Revokes every active token of a user.
     *
     * @param userId user id
     * @return number of updated rows
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update RefreshToken t set t.revoked = true where t.user.id = :userId and t.revoked = false")
    int revokeActiveByUserId(@Param("userId") Long userId);
}
