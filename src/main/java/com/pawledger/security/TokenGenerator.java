package com.pawledger.security;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates URL-safe refresh tokens.
 */
public final class TokenGenerator {

    private final SecureRandom random;
    private final int byteCount;

    /**
     * Creates a generator.
     *
     * @param random secure random source
     * @param byteCount number of random bytes
     */
    public TokenGenerator(SecureRandom random, int byteCount) {
        this.random = random;
        this.byteCount = byteCount;
    }

    /**
     * Returns a new token.
     *
     * @return URL-safe token without padding
     */
    public String generate() {
        byte[] buffer = new byte[byteCount];
        random.nextBytes(buffer);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer);
    }
}
