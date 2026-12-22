package com.pawledger.common.error;

import java.time.Instant;
import java.util.List;

/**
 * Consistent error body for every failed request.
 *
 * @param timestamp UTC time when the error was produced
 * @param status HTTP status
 * @param code stable application code
 * @param message bundle message for the code
 * @param fields field violations, empty when the error is not a validation failure
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        List<FieldErrorResponse> fields
) {
}
