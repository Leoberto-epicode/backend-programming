package com.pawledger.user;

/**
 * Stores profile images outside the database.
 */
public interface ProfileImageStorage {

    /**
     * Creates the storage directory when it is missing.
     */
    void ensureDirectory();

    /**
     * Stores an image under a generated key.
     *
     * @param payload image bytes and media type
     * @return stored metadata
     */
    StoredImage store(ImagePayload payload);

    /**
     * Reads an image by key.
     *
     * @param key storage key
     * @return image bytes
     */
    byte[] read(String key);

    /**
     * Deletes an image when it exists.
     *
     * @param key storage key
     */
    void delete(String key);
}
