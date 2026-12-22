package com.pawledger.user;

import com.pawledger.common.error.ErrorCode;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Detects allowed image formats from their file signatures.
 */
@Component
public final class ImageSignatures {

    private static final Set<String> SUPPORTED = Set.of("image/jpeg", "image/png", "image/webp");

    /**
     * Creates the signature checker.
     */
    public ImageSignatures() {
    }

    /**
     * Returns the media types this checker can verify.
     *
     * @return supported media types
     */
    public Set<String> supported() {
        return SUPPORTED;
    }

    /**
     * Rejects configured media types that cannot be verified.
     *
     * @param contentTypes configured media types
     */
    public void requireSupported(List<String> contentTypes) {
        for (String contentType : contentTypes) {
            if (!SUPPORTED.contains(contentType)) {
                throw new IllegalStateException(ErrorCode.CONFIG_INVALID.code());
            }
        }
    }

    /**
     * Returns whether the bytes match the declared media type.
     *
     * @param contentType declared media type
     * @param content file bytes
     * @return true when the signature matches
     */
    public boolean matches(String contentType, byte[] content) {
        if ("image/jpeg".equals(contentType)) {
            return startsWith(content, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        }
        if ("image/png".equals(contentType)) {
            return startsWith(content, new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        }
        if ("image/webp".equals(contentType)) {
            return webp(content);
        }
        return false;
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        if (content == null || content.length < signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if (content[index] != signature[index]) {
                return false;
            }
        }
        return true;
    }

    private boolean webp(byte[] content) {
        if (content == null || content.length < 12) {
            return false;
        }
        return content[0] == 'R'
                && content[1] == 'I'
                && content[2] == 'F'
                && content[3] == 'F'
                && content[8] == 'W'
                && content[9] == 'E'
                && content[10] == 'B'
                && content[11] == 'P';
    }
}
