package com.hireflow.candidate.repository;

import com.hireflow.candidate.entity.CandidateExperience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateExperienceRepository extends JpaRepository<CandidateExperience, Long> {
    List<CandidateExperience> findByCandidateIdOrderByStartDateDescIdDesc(Long candidateId);

    Optional<CandidateExperience> findByIdAndCandidateId(Long id, Long candidateId);
}
