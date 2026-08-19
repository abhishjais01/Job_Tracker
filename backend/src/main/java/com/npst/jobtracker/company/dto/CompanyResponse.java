package com.npst.jobtracker.company.dto;

import com.npst.jobtracker.company.Company;

import java.time.LocalDateTime;

/**
 * What the API returns for a company. Entities never leave the service layer, so
 * the JSON contract stays independent of the persistence model.
 */
public record CompanyResponse(
        Long id,
        String name,
        String role,
        String location,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getRole(),
                company.getLocation(),
                company.getCreatedAt(),
                company.getUpdatedAt());
    }
}
