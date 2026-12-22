package com.pawledger.web;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.ErrorResponse;
import com.pawledger.common.error.FieldErrorResponse;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Maps failures to the shared error body.
 *
 * <p>Exception messages are not copied to the response or the log. Parser and database messages can
 * contain passwords, emails, or clinical text.
 */
@RestControllerAdvice
public final class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final int FRAME_LIMIT = 8;

    private final Clock clock;
    private final MessageSource messageSource;
    private final Locale locale;

    /**
     * Creates the handler.
     *
     * @param clock clock used for timestamps
     * @param messageSource message bundle
     * @param properties application properties
     */
    public GlobalExceptionHandler(Clock clock, MessageSource messageSource, AppProperties properties) {
        this.clock = clock;
        this.messageSource = messageSource;
        this.locale = Locale.forLanguageTag(properties.errors().locale());
    }

    /**
     * Maps an application error.
     *
     * @param exception application error
     * @return error response
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException exception) {
        log.warn(
                "event=api_error code={} status={} fieldCount={}",
                exception.code().code(),
                exception.status(),
                exception.violations().size()
        );
        return respond(exception.status(), exception.code(), exception.violations());
    }

    /**
     * Maps a body that could not be parsed.
     *
     * @param exception parser failure
     * @return bad request response
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException exception) {
        log.warn("event=malformed_json");
        return respond(400, ErrorCode.MALFORMED_JSON, List.of());
    }

    /**
     * Maps a missing query parameter.
     *
     * @param exception missing parameter
     * @return bad request response
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissing(MissingServletRequestParameterException exception) {
        log.warn("event=missing_parameter parameter={}", exception.getParameterName());
        List<FieldViolation> fields = List.of(new FieldViolation(exception.getParameterName(), ErrorCode.REQUIRED));
        return respond(400, ErrorCode.VALIDATION_FAILED, fields);
    }

    /**
     * Maps a path or query value of the wrong type.
     *
     * @param exception conversion failure
     * @return bad request response
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        log.warn("event=type_mismatch parameter={}", exception.getName());
        List<FieldViolation> fields = List.of(new FieldViolation(exception.getName(), ErrorCode.INVALID_TEXT));
        return respond(400, ErrorCode.VALIDATION_FAILED, fields);
    }

    /**
     * Maps an upload that exceeds the server limit.
     *
     * @param exception size failure
     * @return bad request response
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleUpload(MaxUploadSizeExceededException exception) {
        log.warn("event=upload_too_large");
        return respond(400, ErrorCode.FILE_TOO_LARGE, List.of());
    }

    /**
     * Maps a database constraint failure.
     *
     * @param exception integrity failure
     * @return conflict response
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException exception) {
        log.warn("event=data_integrity exceptionType={}", exception.getClass().getName());
        return respond(409, ErrorCode.DATA_CONFLICT, List.of());
    }

    /**
     * Maps a transaction serialization failure.
     *
     * @param exception concurrency failure
     * @return conflict response
     */
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ErrorResponse> handleConcurrency(ConcurrencyFailureException exception) {
        log.warn("event=concurrency exceptionType={}", exception.getClass().getName());
        return respond(409, ErrorCode.CONCURRENCY_CONFLICT, List.of());
    }

    /**
     * Maps an authorization failure raised by method security.
     *
     * @param exception access failure
     * @return forbidden response
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleDenied(AccessDeniedException exception) {
        log.warn("event=access_denied");
        return respond(403, ErrorCode.ACCESS_DENIED, List.of());
    }

    /**
     * Maps an unknown route.
     *
     * @param exception missing handler
     * @param request current request
     * @return not found response
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoHandler(NoHandlerFoundException exception, HttpServletRequest request) {
        log.warn("event=no_handler method={} pathLength={}", request.getMethod(), request.getRequestURI().length());
        return respond(404, ErrorCode.NOT_FOUND, List.of());
    }

    /**
     * Maps a missing static resource, which Boot 3.5 raises for unknown paths.
     *
     * @param exception missing resource
     * @param request current request
     * @return not found response
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException exception, HttpServletRequest request) {
        log.warn("event=no_handler method={} pathLength={}", request.getMethod(), request.getRequestURI().length());
        return respond(404, ErrorCode.NOT_FOUND, List.of());
    }

    /**
     * Maps an unsupported method.
     *
     * @param exception method failure
     * @return method not allowed response
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethod(HttpRequestMethodNotSupportedException exception) {
        log.warn("event=method_not_allowed");
        return respond(405, ErrorCode.METHOD_NOT_ALLOWED, List.of());
    }

    /**
     * Maps an unsupported media type.
     *
     * @param exception media type failure
     * @return unsupported media type response
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMedia(HttpMediaTypeNotSupportedException exception) {
        log.warn("event=unsupported_media");
        return respond(415, ErrorCode.UNSUPPORTED_MEDIA_TYPE, List.of());
    }

    /**
     * Maps an unexpected failure.
     *
     * @param exception unexpected failure
     * @return internal error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception) {
        log.error(
                "event=unhandled exceptionType={} frames={}",
                exception.getClass().getName(),
                frames(exception)
        );
        return respond(500, ErrorCode.INTERNAL_ERROR, List.of());
    }

    /**
     * Builds a short frame list that omits exception messages.
     *
     * @param exception failure
     * @return class and line pairs
     */
    public String frames(Throwable exception) {
        StackTraceElement[] stack = exception.getStackTrace();
        int limit = Math.min(stack.length, FRAME_LIMIT);
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < limit; index++) {
            if (index > 0) {
                builder.append(',');
            }
            builder.append(stack[index].getClassName()).append(':').append(stack[index].getLineNumber());
        }
        return builder.toString();
    }

    private ResponseEntity<ErrorResponse> respond(int status, ErrorCode code, List<FieldViolation> violations) {
        List<FieldErrorResponse> fields = new ArrayList<>();
        for (FieldViolation violation : violations) {
            fields.add(new FieldErrorResponse(violation.field(), violation.code().code(), message(violation.code())));
        }
        ErrorResponse body = new ErrorResponse(clock.instant(), status, code.code(), message(code), List.copyOf(fields));
        return ResponseEntity.status(status).body(body);
    }

    private String message(ErrorCode code) {
        return messageSource.getMessage(code.code(), null, code.code(), locale);
    }
}
