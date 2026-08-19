package com.npst.jobtracker.application;

/**
 * Thrown when a status change is not permitted by the pipeline. Mapped to 409 by
 * {@code GlobalExceptionHandler} — the request is well formed, it just does not
 * fit the application's current stage.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(ApplicationStatus from, ApplicationStatus to) {
        super(buildMessage(from, to));
    }

    /** Says what was attempted and what would have been valid instead. */
    private static String buildMessage(ApplicationStatus from, ApplicationStatus to) {
        if (from.isTerminal()) {
            return "Application is already %s, which is a final stage; it cannot change to %s"
                    .formatted(from, to);
        }
        if (from == to) {
            return "Application is already %s".formatted(from);
        }
        return "Cannot change status from %s to %s; allowed next: %s"
                .formatted(from, to, from.nextStates());
    }
}
