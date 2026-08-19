package com.npst.jobtracker.application.dto;

import com.npst.jobtracker.application.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Payload for moving an application to its next stage. A value that is not one
 * of the known stages fails during deserialisation and is reported as a bad
 * request, listing the accepted values.
 */
public record StatusChangeRequest(

        @NotNull(message = "status is required")
        ApplicationStatus status) {
}
