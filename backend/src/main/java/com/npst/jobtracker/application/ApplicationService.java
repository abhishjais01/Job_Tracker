package com.npst.jobtracker.application;

import com.npst.jobtracker.application.dto.ApplicationRequest;
import com.npst.jobtracker.application.dto.ApplicationResponse;
import com.npst.jobtracker.common.ResourceNotFoundException;
import com.npst.jobtracker.company.Company;
import com.npst.jobtracker.company.CompanyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private static final String RESOURCE = "Application";

    private final ApplicationRepository applicationRepository;
    private final CompanyService companyService;

    public ApplicationService(ApplicationRepository applicationRepository,
                              CompanyService companyService) {
        this.applicationRepository = applicationRepository;
        this.companyService = companyService;
    }

    @Transactional
    public ApplicationResponse create(Long companyId, ApplicationRequest request) {
        // Resolving the parent first means an unknown company fails as a 404
        // rather than as a foreign key violation at flush time.
        Company company = companyService.getOrThrow(companyId);
        Application saved = applicationRepository.save(
                new Application(company, request.appliedDate(), request.notes()));
        return ApplicationResponse.from(saved);
    }

    /**
     * Lists the applications belonging to one company. An unknown company is a
     * 404 rather than an empty list, so a typo in the id is not mistaken for a
     * company that simply has no applications yet.
     */
    public List<ApplicationResponse> findByCompany(Long companyId) {
        companyService.getOrThrow(companyId);
        return applicationRepository.findByCompanyIdOrderByAppliedDateDescIdDesc(companyId)
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    public ApplicationResponse findById(Long id) {
        return ApplicationResponse.from(getOrThrow(id));
    }

    @Transactional
    public ApplicationResponse update(Long id, ApplicationRequest request) {
        Application application = getOrThrow(id);
        application.updateDetails(request.appliedDate(), request.notes());
        // saveAndFlush so the auditing listener stamps updatedAt before the
        // response is built; a plain dirty check would flush afterwards and
        // return the previous timestamp.
        return ApplicationResponse.from(applicationRepository.saveAndFlush(application));
    }

    @Transactional
    public void delete(Long id) {
        applicationRepository.delete(getOrThrow(id));
    }

    private Application getOrThrow(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
