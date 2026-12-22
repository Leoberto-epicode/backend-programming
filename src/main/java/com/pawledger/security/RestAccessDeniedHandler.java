package com.pawledger.security;

import com.pawledger.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Returns 403 when an authenticated user lacks permission.
 */
@Component
public final class RestAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(RestAccessDeniedHandler.class);

    private final SecurityErrorWriter writer;

    /**
     * Creates the handler.
     *
     * @param writer error writer
     */
    public RestAccessDeniedHandler(SecurityErrorWriter writer) {
        this.writer = writer;
    }

    /**
     * Writes a forbidden error.
     *
     * @param request current request
     * @param response current response
     * @param accessDeniedException framework exception, ignored
     * @throws IOException when the body cannot be written
     */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        log.warn("event=access_denied");
        writer.write(response, 403, ErrorCode.ACCESS_DENIED);
    }
}
