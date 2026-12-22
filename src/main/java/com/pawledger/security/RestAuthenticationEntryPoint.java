package com.pawledger.security;

import com.pawledger.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Returns 401 for protected routes that have no authenticated user.
 *
 * <p>The framework exception is not logged. Its message can contain header fragments.
 */
@Component
public final class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

    private final SecurityErrorWriter writer;

    /**
     * Creates the entry point.
     *
     * @param writer error writer
     */
    public RestAuthenticationEntryPoint(SecurityErrorWriter writer) {
        this.writer = writer;
    }

    /**
     * Writes an unauthenticated error.
     *
     * @param request current request
     * @param response current response
     * @param authException framework exception, ignored
     * @throws IOException when the body cannot be written
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        log.warn("event=unauthenticated");
        writer.write(response, 401, ErrorCode.UNAUTHENTICATED);
    }
}
