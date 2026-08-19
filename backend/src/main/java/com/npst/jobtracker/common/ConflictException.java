package com.npst.jobtracker.common;

/**
 * Thrown when a request is well-formed but clashes with the current state of the
 * data — a duplicate company, or deleting a company that still has applications.
 * Mapped to 409 by {@code GlobalExceptionHandler}.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
