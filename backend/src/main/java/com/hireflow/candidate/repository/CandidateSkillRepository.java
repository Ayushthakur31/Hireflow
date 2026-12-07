package com.hireflow.candidate.repository;

import com.hireflow.candidate.entity.CandidateSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateSkillRepository extends JpaRepository<CandidateSkill, Long> {
    List<CandidateSkill> findByCandidateIdOrderByIdAsc(Long candidateId);

    Optional<CandidateSkill> findByIdAndCandidateId(Long id, Long candidateId);

    Optional<CandidateSkill> findByCandidateIdAndSkillNormalizedName(Long candidateId, String normalizedName);

    void deleteByCandidateId(Long candidateId);
}
