package com.npst.jobtracker.application;

import com.npst.jobtracker.application.dto.ApplicationRequest;
import com.npst.jobtracker.application.dto.ApplicationResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

/**
 * Applications addressed through their parent company. Kept separate from
 * {@link ApplicationController} so each controller owns a single URL space.
 */
@RestController
@RequestMapping("/api/companies/{companyId}/applications")
public class CompanyApplicationController {

    private final ApplicationService applicationService;

    public CompanyApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@PathVariable Long companyId,
                                                      @Valid @RequestBody ApplicationRequest request,
                                                      UriComponentsBuilder uriBuilder) {
        ApplicationResponse created = applicationService.create(companyId, request);
        // Points at the flat resource, which is where the application is edited.
        return ResponseEntity
                .created(uriBuilder.path("/api/applications/{id}").build(created.id()))
                .body(created);
    }

    @GetMapping
    public List<ApplicationResponse> listByCompany(@PathVariable Long companyId) {
        return applicationService.findByCompany(companyId);
    }
}
