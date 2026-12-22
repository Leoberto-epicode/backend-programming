package com.pawledger.security;

import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Valid password hash used when the login email does not exist.
 *
 * <p>Comparing against this hash keeps the response time similar for unknown emails and wrong
 * passwords. The value is random per process and is never logged.
 */
@Component
public final class DummyPasswordHash {

    private final String value;

    /**
     * Creates a dummy hash.
     *
     * @param encoder password encoder
     */
    public DummyPasswordHash(PasswordEncoder encoder) {
        this.value = encoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Returns the dummy hash.
     *
     * @return bcrypt hash
     */
    public String value() {
        return value;
    }
}
