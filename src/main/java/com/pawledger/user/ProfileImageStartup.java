package com.pawledger.user;

import com.pawledger.config.AppProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Prepares profile image storage before requests are served.
 */
@Component
@Order(0)
public final class ProfileImageStartup implements ApplicationRunner {

    private final ProfileImageStorage storage;
    private final ImageSignatures signatures;
    private final AppProperties properties;

    /**
     * Creates the startup check.
     *
     * @param storage image storage
     * @param signatures signature checker
     * @param properties application properties
     */
    public ProfileImageStartup(ProfileImageStorage storage, ImageSignatures signatures, AppProperties properties) {
        this.storage = storage;
        this.signatures = signatures;
        this.properties = properties;
    }

    /**
     * Creates the directory and checks configured media types.
     *
     * @param args startup arguments, unused
     */
    @Override
    public void run(ApplicationArguments args) {
        prepare(storage, signatures, properties.storage().allowedContentTypes());
    }

    /**
     * Prepares storage and rejects unsupported media types.
     *
     * @param storage image storage
     * @param signatures signature checker
     * @param contentTypes configured media types
     */
    public void prepare(ProfileImageStorage storage, ImageSignatures signatures, java.util.List<String> contentTypes) {
        signatures.requireSupported(contentTypes);
        storage.ensureDirectory();
    }
}
