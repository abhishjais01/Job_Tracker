package com.npst.jobtracker.common;

/**
 * Thrown when a requested entity does not exist. Mapped to 404 by
 * {@code GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Long id) {
        super("%s with id %d was not found".formatted(resource, id));
    }
}
