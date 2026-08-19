package com.npst.jobtracker.company;

import com.npst.jobtracker.common.PageResponse;
import com.npst.jobtracker.company.dto.CompanyRequest;
import com.npst.jobtracker.company.dto.CompanyResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> create(@Valid @RequestBody CompanyRequest request,
                                                  UriComponentsBuilder uriBuilder) {
        CompanyResponse created = companyService.create(request);
        return ResponseEntity
                .created(uriBuilder.path("/api/companies/{id}").build(created.id()))
                .body(created);
    }

    /**
     * Newest first by default. Page size and sort order are overridable with the
     * standard {@code ?page=}, {@code ?size=} and {@code ?sort=} parameters.
     */
    @GetMapping
    public PageResponse<CompanyResponse> list(
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return companyService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public CompanyResponse getById(@PathVariable Long id) {
        return companyService.findById(id);
    }

    @PutMapping("/{id}")
    public CompanyResponse update(@PathVariable Long id,
                                  @Valid @RequestBody CompanyRequest request) {
        return companyService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id,
                                       @RequestParam(defaultValue = "false") boolean cascade) {
        companyService.delete(id, cascade);
        return ResponseEntity.noContent().build();
    }
}
