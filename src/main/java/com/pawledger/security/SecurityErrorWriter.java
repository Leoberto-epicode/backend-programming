package com.pawledger.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.ErrorResponse;
import com.pawledger.config.AppProperties;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/**
 * Writes the shared JSON error body from servlet filters.
 */
@Component
public final class SecurityErrorWriter {

    private final ObjectMapper objectMapper;
    private final MessageSource messageSource;
    private final Clock clock;
    private final Locale locale;

    /**
     * Creates the writer.
     *
     * @param objectMapper JSON mapper
     * @param messageSource message bundle
     * @param clock clock used for timestamps
     * @param properties application properties
     */
    public SecurityErrorWriter(
            ObjectMapper objectMapper,
            MessageSource messageSource,
            Clock clock,
            AppProperties properties
    ) {
        this.objectMapper = objectMapper;
        this.messageSource = messageSource;
        this.clock = clock;
        this.locale = Locale.forLanguageTag(properties.errors().locale());
    }

    /**
     * Writes an error when the response is still open.
     *
     * @param response servlet response
     * @param status HTTP status
     * @param code stable error code
     * @throws IOException when the body cannot be written
     */
    public void write(HttpServletResponse response, int status, ErrorCode code) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String message = messageSource.getMessage(code.code(), null, code.code(), locale);
        ErrorResponse body = new ErrorResponse(clock.instant(), status, code.code(), message, List.of());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
