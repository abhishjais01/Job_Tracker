package com.npst.jobtracker.common;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The single error shape returned by every failed request, so a client can
 * branch on {@code status} and {@code error} without parsing prose.
 *
 * <p>{@code fieldErrors} is null for anything that is not a validation failure
 * and is then dropped from the JSON, since Jackson is configured to omit nulls.
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors) {

    /** One rejected field of a request body. */
    public record FieldError(String field, String message) {
    }

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, null);
    }

    public static ApiError of(int status, String error, String message, String path,
                              List<FieldError> fieldErrors) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, fieldErrors);
    }
}
