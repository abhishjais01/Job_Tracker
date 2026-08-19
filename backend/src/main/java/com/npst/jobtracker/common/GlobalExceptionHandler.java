package com.npst.jobtracker.common;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.npst.jobtracker.application.InvalidStatusTransitionException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Turns exceptions into the {@link ApiError} contract, keeping the three failure
 * categories distinct: bad input (400), not found (404), state conflict (409),
 * and anything unexpected (500).
 *
 * <p>Controllers and services therefore never build error responses themselves —
 * they throw, and the mapping lives here alone.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Bean Validation rejected one or more fields of the request body. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex,
                                                     HttpServletRequest request) {
        List<ApiError.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldError(error.getField(), error.getDefaultMessage()))
                .toList();

        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Request validation failed", request, fieldErrors);
    }

    /**
     * The body could not be parsed at all — malformed JSON, an unparseable date,
     * or a value that is not a member of the target enum. The cause is not
     * echoed back because it can contain internal type names.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex,
                                                         HttpServletRequest request) {
        log.debug("Unreadable request body on {}", request.getRequestURI(), ex);
        return build(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                describeUnreadableBody(ex), request, null);
    }

    /**
     * A value outside a fixed set of constants is the common case here, so it is
     * worth naming the accepted values instead of reporting a generic parse
     * failure. Anything else stays generic, since parser messages can expose
     * internal type names.
     */
    private String describeUnreadableBody(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof InvalidFormatException cause
                && cause.getTargetType() != null
                && cause.getTargetType().isEnum()) {
            return "'%s' is not a valid value; expected one of %s".formatted(
                    cause.getValue(), Arrays.toString(cause.getTargetType().getEnumConstants()));
        }
        return "Request body is missing or malformed";
    }

    /** A path variable or query parameter had the wrong type, e.g. /api/companies/abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                       HttpServletRequest request) {
        String message = "Parameter '%s' has an invalid value: %s"
                .formatted(ex.getName(), ex.getValue());

        // For a fixed set of constants, naming the accepted values is far more
        // useful than reporting that the value did not convert.
        Class<?> required = ex.getRequiredType();
        if (required != null && required.isEnum()) {
            message += "; expected one of %s".formatted(Arrays.toString(required.getEnumConstants()));
        }
        return build(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", message, request, null);
    }

    /**
     * {@code ?sort=} named a field that does not exist on the entity. That is bad
     * input, not a server fault, so it must not surface as a 500.
     */
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApiError> handleUnknownSortProperty(PropertyReferenceException ex,
                                                              HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Cannot sort by '%s': no such field".formatted(ex.getPropertyName()),
                request, null);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex,
                                                   HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), request, null);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> handleConflict(ConflictException ex,
                                                   HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), request, null);
    }

    /**
     * The status pipeline rejected a stage change. Given its own error code so a
     * client can tell it apart from other conflicts.
     */
    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ResponseEntity<ApiError> handleInvalidStatusTransition(
            InvalidStatusTransitionException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                ex.getMessage(), request, null);
    }

    /**
     * Backstop for a constraint the service checks did not catch, such as two
     * concurrent requests inserting the same company.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex,
                                                        HttpServletRequest request) {
        log.warn("Database constraint violated on {}", request.getRequestURI(), ex);
        return build(HttpStatus.CONFLICT, "CONFLICT",
                "The request conflicts with existing data", request, null);
    }

    /**
     * Anything unanticipated. The error is logged in full against a generated id
     * that is echoed to the caller, so a report can be traced without the
     * response ever carrying a stack trace.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        String errorId = UUID.randomUUID().toString();
        log.error("Unhandled error [{}] on {}", errorId, request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Unexpected server error (reference: %s)".formatted(errorId), request, null);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String error, String message,
                                           HttpServletRequest request,
                                           List<ApiError.FieldError> fieldErrors) {
        return ResponseEntity.status(status).body(
                ApiError.of(status.value(), error, message, request.getRequestURI(), fieldErrors));
    }
}
