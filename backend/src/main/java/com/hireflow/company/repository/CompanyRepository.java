package com.hireflow.company.repository;

import com.hireflow.company.entity.Company;
import com.hireflow.entity.CompanyVerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlug(String slug);

    Page<Company> findByVerificationStatus(CompanyVerificationStatus status, Pageable pageable);

    Page<Company> findByNameContainingIgnoreCase(String keyword, Pageable pageable);

    Page<Company> findByVerificationStatusAndNameContainingIgnoreCase(
            CompanyVerificationStatus status,
            String keyword,
            Pageable pageable);

    long countByVerificationStatus(CompanyVerificationStatus status);
}
