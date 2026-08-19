package com.npst.jobtracker.company;

import com.npst.jobtracker.application.ApplicationRepository;
import com.npst.jobtracker.common.ConflictException;
import com.npst.jobtracker.common.ResourceNotFoundException;
import com.npst.jobtracker.company.dto.CompanyRequest;
import com.npst.jobtracker.company.dto.CompanyResponse;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business rules for companies. The controller does no logic of its own; every
 * decision — including "does this duplicate an existing posting?" — lives here.
 */
@Service
@Transactional(readOnly = true)
public class CompanyService {

    private static final String RESOURCE = "Company";

    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;

    public CompanyService(CompanyRepository companyRepository,
                          ApplicationRepository applicationRepository) {
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional
    public CompanyResponse create(CompanyRequest request) {
        if (companyRepository.existsByNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
                request.name(), request.role(), request.location())) {
            throw new ConflictException(duplicateMessage(request));
        }
        Company saved = companyRepository.save(
                new Company(request.name(), request.role(), request.location()));
        return CompanyResponse.from(saved);
    }

    public List<CompanyResponse> findAll() {
        return companyRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(CompanyResponse::from)
                .toList();
    }

    public CompanyResponse findById(Long id) {
        return CompanyResponse.from(getOrThrow(id));
    }

    @Transactional
    public CompanyResponse update(Long id, CompanyRequest request) {
        Company company = getOrThrow(id);
        if (companyRepository.existsByIdNotAndNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
                id, request.name(), request.role(), request.location())) {
            throw new ConflictException(duplicateMessage(request));
        }
        company.update(request.name(), request.role(), request.location());
        // saveAndFlush so @LastModifiedDate fires before we read updatedAt for the
        // response; a plain dirty-check would flush after the mapping and return
        // the stale timestamp.
        return CompanyResponse.from(companyRepository.saveAndFlush(company));
    }

    /**
     * Deletes a company. A company that still has applications is refused, so a
     * stray delete cannot silently discard history; passing {@code cascade}
     * removes the applications along with it.
     *
     * @param cascade delete the company's applications instead of refusing
     */
    @Transactional
    public void delete(Long id, boolean cascade) {
        Company company = getOrThrow(id);
        if (applicationRepository.existsByCompanyId(id)) {
            if (!cascade) {
                throw new ConflictException(
                        "Company %d still has applications; delete them first or retry with cascade=true"
                                .formatted(id));
            }
            applicationRepository.deleteByCompanyId(id);
        }
        companyRepository.delete(company);
    }

    /**
     * Loads a company or throws. Exposed so other services can resolve a parent
     * reference without duplicating the not-found handling.
     */
    public Company getOrThrow(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    private String duplicateMessage(CompanyRequest request) {
        return "A company named '%s' with role '%s' in '%s' already exists"
                .formatted(request.name(), request.role(), request.location());
    }
}
