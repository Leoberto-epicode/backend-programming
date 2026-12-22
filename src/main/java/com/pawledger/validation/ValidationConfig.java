package com.pawledger.validation;

import com.pawledger.config.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Validation beans.
 */
@Configuration
public class ValidationConfig {

    /**
     * Creates the configuration.
     */
    public ValidationConfig() {
    }

    /**
     * Returns the password policy.
     *
     * @return password policy
     */
    @Bean
    public PasswordPolicy passwordPolicy() {
        return new PasswordPolicy();
    }

    /**
     * Returns request constraints.
     *
     * @param properties application properties
     * @param passwordPolicy password policy
     * @return constraints
     */
    @Bean
    public InputConstraints inputConstraints(AppProperties properties, PasswordPolicy passwordPolicy) {
        return InputConstraints.from(properties, passwordPolicy);
    }
}
