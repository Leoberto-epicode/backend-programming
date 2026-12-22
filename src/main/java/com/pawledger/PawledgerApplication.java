package com.pawledger;

import com.pawledger.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Veterinary clinic API.
 *
 * <p>The generated in-memory user is disabled because login verifies passwords in {@code AuthService}.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableConfigurationProperties(AppProperties.class)
public class PawledgerApplication {

    /**
     * Creates the application.
     */
    public PawledgerApplication() {
    }

    /**
     * Starts the application.
     *
     * @param args process arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(PawledgerApplication.class, args);
    }
}
