package com.npst.jobtracker.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Payload for creating or editing an application.
 *
 * <p>There is intentionally no {@code status} field. A new application always
 * opens at {@code APPLIED}, and later stage changes go through their own
 * endpoint, so an invalid stage cannot be expressed here at all.
 */
public record ApplicationRequest(

        @NotNull(message = "appliedDate is required")
        @PastOrPresent(message = "appliedDate cannot be in the future")
        LocalDate appliedDate,

        @Size(max = 1000, message = "notes must be at most 1000 characters")
        String notes) {

    /** Blank notes are stored as null rather than an empty string. */
    public ApplicationRequest {
        if (notes != null) {
            notes = notes.trim();
            if (notes.isEmpty()) {
                notes = null;
            }
        }
    }
}
