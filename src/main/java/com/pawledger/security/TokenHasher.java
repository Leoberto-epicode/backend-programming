package com.pawledger.security;

import com.pawledger.common.error.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Digests refresh tokens before they are stored or compared.
 */
public final class TokenHasher {

    private final String algorithm;

    /**
     * Creates a hasher.
     *
     * @param algorithm configured digest name
     */
    public TokenHasher(String algorithm) {
        this.algorithm = algorithm;
    }

    /**
     * Returns the hex digest of a raw token.
     *
     * @param raw token presented by the client
     * @return hex digest
     */
    public String hash(String raw) {
        try {
            byte[] digested = MessageDigest.getInstance(algorithm).digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digested);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ErrorCode.CONFIG_INVALID.code());
        }
    }
}
