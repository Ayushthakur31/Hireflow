package com.hireflow.application.repository;

import com.hireflow.application.entity.Application;
import com.hireflow.entity.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobIdAndCandidateId(Long jobId, Long candidateId);

    boolean existsByCandidateIdAndJobCompanyId(Long candidateId, Long companyId);

    boolean existsByResumeId(Long resumeId);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    Optional<Application> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    Page<Application> findByCandidateId(Long candidateId, Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    Page<Application> findByJobId(Long jobId, Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    Page<Application> findByJobIdAndStatus(Long jobId, ApplicationStatus status, Pageable pageable);

    long countByCandidateId(Long candidateId);

    long countByCandidateIdAndStatus(Long candidateId, ApplicationStatus status);

    long countByJobCompanyId(Long companyId);

    long countByJobCompanyIdAndStatus(Long companyId, ApplicationStatus status);

    long countByStatus(ApplicationStatus status);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    Page<Application> findByStatus(ApplicationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    Page<Application> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = {"job", "job.company", "candidate", "candidate.user"})
    List<Application> findByJobIdOrderByAppliedAtAsc(Long jobId);

    @Query("select a.status, count(a) from Application a where a.candidate.id = :candidateId group by a.status")
    List<Object[]> countGroupedByStatusForCandidate(@Param("candidateId") Long candidateId);

    @Query("select a.status, count(a) from Application a where a.job.company.id = :companyId group by a.status")
    List<Object[]> countGroupedByStatusForCompany(@Param("companyId") Long companyId);

    @Query("select a.status, count(a) from Application a group by a.status")
    List<Object[]> countGroupedByStatus();

    @Query("""
            select a.job.id, a.job.title, a.job.status, count(a),
                   sum(case when a.status = com.hireflow.entity.ApplicationStatus.SHORTLISTED then 1L else 0L end),
                   sum(case when a.status = com.hireflow.entity.ApplicationStatus.INTERVIEW_SCHEDULED then 1L else 0L end),
                   sum(case when a.status = com.hireflow.entity.ApplicationStatus.SELECTED then 1L else 0L end)
            from Application a
            where a.job.company.id = :companyId
            group by a.job.id, a.job.title, a.job.status
            order by count(a) desc
            """)
    List<Object[]> getJobWiseStatsForCompany(@Param("companyId") Long companyId);

    @Query("select a.appliedAt from Application a where a.candidate.id = :candidateId and a.appliedAt >= :since order by a.appliedAt asc")
    List<Instant> findAppliedAtSinceForCandidate(@Param("candidateId") Long candidateId, @Param("since") Instant since);

    @Query("select a.appliedAt from Application a where a.appliedAt >= :since order by a.appliedAt asc")
    List<Instant> findAppliedAtSince(@Param("since") Instant since);
}
