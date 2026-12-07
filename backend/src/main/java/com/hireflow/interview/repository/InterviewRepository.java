package com.hireflow.interview.repository;

import com.hireflow.entity.InterviewStatus;
import com.hireflow.interview.entity.Interview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    @EntityGraph(attributePaths = {
        "application", "application.job", "application.job.company",
        "application.candidate", "application.candidate.user",
        "scheduledByRecruiter", "scheduledByRecruiter.user"
    })
    Optional<Interview> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {
        "application", "application.job", "application.job.company",
        "application.candidate", "application.candidate.user",
        "scheduledByRecruiter", "scheduledByRecruiter.user"
    })
    Page<Interview> findByApplicationCandidateId(Long candidateId, Pageable pageable);

    @EntityGraph(attributePaths = {
        "application", "application.job", "application.job.company",
        "application.candidate", "application.candidate.user",
        "scheduledByRecruiter", "scheduledByRecruiter.user"
    })
    Page<Interview> findByApplicationJobCompanyId(Long companyId, Pageable pageable);

    @EntityGraph(attributePaths = {
        "application", "application.job", "application.job.company",
        "application.candidate", "application.candidate.user",
        "scheduledByRecruiter", "scheduledByRecruiter.user"
    })
    List<Interview> findByApplicationCandidateIdAndStatusInAndScheduledAtAfterOrderByScheduledAtAsc(
            Long candidateId,
            Collection<InterviewStatus> statuses,
            Instant after);

    @EntityGraph(attributePaths = {
        "application", "application.job", "application.job.company",
        "application.candidate", "application.candidate.user",
        "scheduledByRecruiter", "scheduledByRecruiter.user"
    })
    List<Interview> findByApplicationJobCompanyIdAndStatusInAndScheduledAtAfterOrderByScheduledAtAsc(
            Long companyId,
            Collection<InterviewStatus> statuses,
            Instant after);

    long countByApplicationCandidateIdAndStatusInAndScheduledAtAfter(
            Long candidateId,
            Collection<InterviewStatus> statuses,
            Instant after);

    long countByApplicationJobCompanyIdAndStatusInAndScheduledAtAfter(
            Long companyId,
            Collection<InterviewStatus> statuses,
            Instant after);

    long countByApplicationJobCompanyId(Long companyId);

    long countByApplicationJobCompanyIdAndStatusIn(Long companyId, Collection<InterviewStatus> statuses);
}
