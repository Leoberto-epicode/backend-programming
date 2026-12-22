package com.pawledger.user;

/**
 * Uploaded profile image before it is stored.
 *
 * @param contentType declared media type
 * @param bytes file bytes
 */
public record ImagePayload(String contentType, byte[] bytes) {
}
