package com.pawledger.user;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Stores profile images on the local filesystem.
 *
 * <p>Keys are generated UUIDs. A key that escapes the configured directory is rejected.
 */
@Component
public final class FileSystemProfileImageStorage implements ProfileImageStorage {

    private static final Logger log = LoggerFactory.getLogger(FileSystemProfileImageStorage.class);
    private static final Pattern KEY = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    );

    private final Path root;

    /**
     * Creates the storage.
     *
     * @param properties application properties
     */
    @Autowired
    public FileSystemProfileImageStorage(AppProperties properties) {
        this.root = Path.of(properties.storage().profileImageDir()).toAbsolutePath().normalize();
    }

    /**
     * Creates the storage for a known directory.
     *
     * @param directory absolute or relative directory
     */
    public FileSystemProfileImageStorage(Path directory) {
        this.root = directory.toAbsolutePath().normalize();
    }

    /**
     * Creates the directory when it is missing.
     */
    @Override
    public void ensureDirectory() {
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            log.error("event=storage_dir_failed exceptionType={}", ex.getClass().getName());
            throw new IllegalStateException(ErrorCode.CONFIG_INVALID.code());
        }
    }

    /**
     * Writes the image under a new UUID key.
     *
     * @param payload image bytes and media type
     * @return stored metadata
     */
    @Override
    public StoredImage store(ImagePayload payload) {
        String key = UUID.randomUUID().toString();
        Path target = resolve(key);
        try {
            Files.write(target, payload.bytes());
        } catch (IOException ex) {
            log.error("event=storage_write_failed exceptionType={}", ex.getClass().getName());
            throw ApiException.internal(ErrorCode.INTERNAL_ERROR);
        }
        return new StoredImage(key, payload.contentType());
    }

    /**
     * Reads an image.
     *
     * @param key storage key
     * @return image bytes
     */
    @Override
    public byte[] read(String key) {
        Path target = resolve(key);
        if (!Files.exists(target)) {
            throw ApiException.notFound(ErrorCode.PROFILE_IMAGE_NOT_FOUND);
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            log.error("event=storage_read_failed exceptionType={}", ex.getClass().getName());
            throw ApiException.internal(ErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * Deletes an image when the key is valid and the file exists.
     *
     * @param key storage key
     */
    @Override
    public void delete(String key) {
        if (key == null) {
            return;
        }
        Path target = resolve(key);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("event=storage_delete_failed exceptionType={}", ex.getClass().getName());
        }
    }

    /**
     * Resolves a key inside the storage root.
     *
     * @param key storage key
     * @return normalized path
     */
    public Path resolve(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw ApiException.badRequest(ErrorCode.INVALID_STORAGE_KEY);
        }
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw ApiException.badRequest(ErrorCode.INVALID_STORAGE_KEY);
        }
        return target;
    }
}
