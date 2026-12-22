package com.pawledger.auth;

import com.pawledger.config.AppProperties;
import com.pawledger.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Creates the configured administrator after configuration has been validated.
 */
@Component
@Order(1)
public final class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final AppProperties properties;
    private final UserService userService;

    /**
     * Creates the runner.
     *
     * @param properties application properties
     * @param userService user service
     */
    public BootstrapAdminRunner(AppProperties properties, UserService userService) {
        this.properties = properties;
        this.userService = userService;
    }

    /**
     * Creates the administrator when bootstrap is enabled.
     *
     * @param args startup arguments, unused
     */
    @Override
    public void run(ApplicationArguments args) {
        if (!properties.bootstrap().enabled()) {
            log.info("event=bootstrap_disabled");
            return;
        }
        AppProperties.Bootstrap bootstrap = properties.bootstrap();
        userService.bootstrapAdmin(
                bootstrap.email(),
                bootstrap.password(),
                bootstrap.firstName(),
                bootstrap.lastName(),
                bootstrap.phone()
        );
    }
}
