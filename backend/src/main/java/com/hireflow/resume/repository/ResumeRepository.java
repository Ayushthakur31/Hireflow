package com.hireflow.resume.repository;

import com.hireflow.resume.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByCandidateIdOrderByCreatedAtDescIdDesc(Long candidateId);

    Optional<Resume> findByIdAndCandidateId(Long id, Long candidateId);

    Optional<Resume> findByCandidateIdAndIsActiveTrue(Long candidateId);
}
