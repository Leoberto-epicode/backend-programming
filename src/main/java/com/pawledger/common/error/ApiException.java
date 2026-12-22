package com.pawledger.common.error;

import java.util.List;

/**
 * Application error that maps to an HTTP response without carrying user input.
 */
public final class ApiException extends RuntimeException {

    private final int status;
    private final ErrorCode code;
    private final List<FieldViolation> violations;

    private ApiException(int status, ErrorCode code, List<FieldViolation> violations) {
        super(code.code());
        this.status = status;
        this.code = code;
        this.violations = violations;
    }

    /**
     * Creates a 400 error.
     *
     * @param code stable error code
     * @return bad request exception
     */
    public static ApiException badRequest(ErrorCode code) {
        return new ApiException(400, code, List.of());
    }

    /**
     * Creates a 400 error with field violations.
     *
     * @param code stable top-level error code
     * @param violations field codes safe to return
     * @return bad request exception
     */
    public static ApiException badRequest(ErrorCode code, List<FieldViolation> violations) {
        return new ApiException(400, code, List.copyOf(violations));
    }

    /**
     * Creates a 401 error.
     *
     * @param code stable error code
     * @return unauthorized exception
     */
    public static ApiException unauthorized(ErrorCode code) {
        return new ApiException(401, code, List.of());
    }

    /**
     * Creates a 403 error.
     *
     * @param code stable error code
     * @return forbidden exception
     */
    public static ApiException forbidden(ErrorCode code) {
        return new ApiException(403, code, List.of());
    }

    /**
     * Creates a 404 error.
     *
     * @param code stable error code
     * @return not found exception
     */
    public static ApiException notFound(ErrorCode code) {
        return new ApiException(404, code, List.of());
    }

    /**
     * Creates a 409 error.
     *
     * @param code stable error code
     * @return conflict exception
     */
    public static ApiException conflict(ErrorCode code) {
        return new ApiException(409, code, List.of());
    }

    /**
     * Creates a 500 error.
     *
     * @param code stable error code
     * @return internal error exception
     */
    public static ApiException internal(ErrorCode code) {
        return new ApiException(500, code, List.of());
    }

    /**
     * Creates a 503 error.
     *
     * @param code stable error code
     * @return unavailable exception
     */
    public static ApiException unavailable(ErrorCode code) {
        return new ApiException(503, code, List.of());
    }

    /**
     * Returns the HTTP status.
     *
     * @return status code
     */
    public int status() {
        return status;
    }

    /**
     * Returns the stable error code.
     *
     * @return error code
     */
    public ErrorCode code() {
        return code;
    }

    /**
     * Returns field violations.
     *
     * @return immutable violations, possibly empty
     */
    public List<FieldViolation> violations() {
        return violations;
    }
}
