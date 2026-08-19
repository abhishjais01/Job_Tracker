package com.npst.jobtracker.application.dto;

import com.npst.jobtracker.application.Application;
import com.npst.jobtracker.application.ApplicationStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * What the API returns for an application. The parent is flattened to an id and a
 * name so a client rendering a list does not have to fetch each company itself.
 */
public record ApplicationResponse(
        Long id,
        Long companyId,
        String companyName,
        ApplicationStatus status,
        /** Stages this application may move to next; empty once it is final. */
        Set<ApplicationStatus> nextStates,
        LocalDate appliedDate,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    /**
     * Must be called inside the transaction that loaded the application, since
     * reading the company triggers the lazy fetch.
     */
    public static ApplicationResponse from(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getCompany().getId(),
                application.getCompany().getName(),
                application.getStatus(),
                application.getStatus().nextStates(),
                application.getAppliedDate(),
                application.getNotes(),
                application.getCreatedAt(),
                application.getUpdatedAt());
    }
}
