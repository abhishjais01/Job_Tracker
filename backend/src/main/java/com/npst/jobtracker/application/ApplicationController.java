package com.npst.jobtracker.application;

import com.npst.jobtracker.application.dto.ApplicationRequest;
import com.npst.jobtracker.application.dto.ApplicationResponse;
import com.npst.jobtracker.application.dto.StatusChangeRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operations on an application by its own id. Creating and listing happen under
 * the parent company, in {@link CompanyApplicationController}.
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/{id}")
    public ApplicationResponse getById(@PathVariable Long id) {
        return applicationService.findById(id);
    }

    @PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable Long id,
                                      @Valid @RequestBody ApplicationRequest request) {
        return applicationService.update(id, request);
    }

    /**
     * The only way to change an application's stage. Kept separate from PUT so
     * the pipeline has a single entry point.
     */
    @PatchMapping("/{id}/status")
    public ApplicationResponse changeStatus(@PathVariable Long id,
                                            @Valid @RequestBody StatusChangeRequest request) {
        return applicationService.changeStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        applicationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
