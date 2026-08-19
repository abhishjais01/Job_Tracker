package com.npst.jobtracker.company;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    boolean existsByNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
            String name, String role, String location);

    boolean existsByIdNotAndNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
            Long id, String name, String role, String location);
}
