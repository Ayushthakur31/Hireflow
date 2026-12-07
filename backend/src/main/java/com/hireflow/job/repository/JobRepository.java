package com.hireflow.job.repository;

import com.hireflow.entity.JobStatus;
import com.hireflow.job.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    @Override
    @EntityGraph(attributePaths = {"company", "recruiter", "recruiter.user"})
    Page<Job> findAll(@Nullable Specification<Job> spec, @NonNull Pageable pageable);

    @EntityGraph(attributePaths = {"company", "recruiter", "recruiter.user"})
    Optional<Job> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"company", "recruiter", "recruiter.user"})
    Page<Job> findByStatus(JobStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"company", "recruiter", "recruiter.user"})
    Page<Job> findByRecruiterId(Long recruiterId, Pageable pageable);

    @EntityGraph(attributePaths = {"company", "recruiter", "recruiter.user"})
    Page<Job> findByCompanyId(Long companyId, Pageable pageable);

    long countByCompanyId(Long companyId);

    long countByCompanyIdAndStatus(Long companyId, JobStatus status);

    long countByStatus(JobStatus status);
}
