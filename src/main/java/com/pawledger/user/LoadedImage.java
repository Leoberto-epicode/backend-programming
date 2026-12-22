package com.pawledger.user;

/**
 * Profile image ready to be returned.
 *
 * @param contentType stored media type
 * @param bytes file bytes
 */
public record LoadedImage(String contentType, byte[] bytes) {
}
