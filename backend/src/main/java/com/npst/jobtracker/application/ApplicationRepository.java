package com.npst.jobtracker.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    /** Newest application first, which is the order the listing view expects. */
    List<Application> findByCompanyIdOrderByAppliedDateDescIdDesc(Long companyId);

    /** Guards deletion of a company that still has applications attached. */
    boolean existsByCompanyId(Long companyId);

    /** Removes every application of a company so the parent row can be deleted. */
    void deleteByCompanyId(Long companyId);
}
