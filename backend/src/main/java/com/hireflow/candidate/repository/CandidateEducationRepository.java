package com.hireflow.candidate.repository;

import com.hireflow.candidate.entity.CandidateEducation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateEducationRepository extends JpaRepository<CandidateEducation, Long> {
    List<CandidateEducation> findByCandidateIdOrderByStartYearDescIdDesc(Long candidateId);

    Optional<CandidateEducation> findByIdAndCandidateId(Long id, Long candidateId);
}
