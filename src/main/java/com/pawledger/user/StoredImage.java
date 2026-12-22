package com.pawledger.user;

/**
 * Metadata of an image that was written to storage.
 *
 * @param key storage key
 * @param contentType stored media type
 */
public record StoredImage(String key, String contentType) {
}
