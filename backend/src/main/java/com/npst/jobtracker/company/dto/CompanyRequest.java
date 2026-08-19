package com.npst.jobtracker.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating or replacing a company. Used by both POST and PUT — the
 * two accept exactly the same fields, so a second near-identical DTO would be
 * noise.
 */
public record CompanyRequest(

        @NotBlank(message = "name is required")
        @Size(max = 120, message = "name must be at most 120 characters")
        String name,

        @NotBlank(message = "role is required")
        @Size(max = 120, message = "role must be at most 120 characters")
        String role,

        @NotBlank(message = "location is required")
        @Size(max = 120, message = "location must be at most 120 characters")
        String location) {

    /** Trims incoming text so " Acme " and "Acme" cannot both exist. */
    public CompanyRequest {
        name = name == null ? null : name.trim();
        role = role == null ? null : role.trim();
        location = location == null ? null : location.trim();
    }
}
