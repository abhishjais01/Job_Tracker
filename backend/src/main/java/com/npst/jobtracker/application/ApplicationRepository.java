package com.npst.jobtracker.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    Page<Application> findByCompanyId(Long companyId, Pageable pageable);

    /** Same listing, narrowed to a single stage. */
    Page<Application> findByCompanyIdAndStatus(Long companyId, ApplicationStatus status,
                                               Pageable pageable);

    /** Guards deletion of a company that still has applications attached. */
    boolean existsByCompanyId(Long companyId);

    /** Removes every application of a company so the parent row can be deleted. */
    void deleteByCompanyId(Long companyId);
}
