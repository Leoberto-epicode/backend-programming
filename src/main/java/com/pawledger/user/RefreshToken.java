package com.pawledger.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Stored digest of a refresh token.
 *
 * <p>The raw token is never persisted.
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked;

    /**
     * Creates an empty token for JPA.
     */
    protected RefreshToken() {
    }

    /**
     * Creates an active refresh token.
     *
     * @param user owner
     * @param tokenHash digest of the raw token
     * @param expiresAt expiration instant
     */
    public RefreshToken(User user, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.revoked = false;
    }

    /**
     * Returns the identifier.
     *
     * @return identifier, or null when transient
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the owner.
     *
     * @return owner
     */
    public User getUser() {
        return user;
    }

    /**
     * Returns the token digest.
     *
     * @return hex digest
     */
    public String getTokenHash() {
        return tokenHash;
    }

    /**
     * Returns the expiration instant.
     *
     * @return expiration instant
     */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    /**
     * Returns whether the token was revoked.
     *
     * @return true when revoked
     */
    public boolean isRevoked() {
        return revoked;
    }

    /**
     * Revokes the token.
     */
    public void revoke() {
        this.revoked = true;
    }
}
