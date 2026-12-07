package com.hireflow.candidate.repository;

import com.hireflow.candidate.entity.CandidateCertification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateCertificationRepository extends JpaRepository<CandidateCertification, Long> {
    List<CandidateCertification> findByCandidateIdOrderByIssueDateDescIdDesc(Long candidateId);

    Optional<CandidateCertification> findByIdAndCandidateId(Long id, Long candidateId);
}
