package com.hireflow.job.repository;

import com.hireflow.job.entity.JobSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface JobSkillRepository extends JpaRepository<JobSkill, Long> {

    List<JobSkill> findByJobId(Long jobId);

    List<JobSkill> findByJobIdIn(Collection<Long> jobIds);

    void deleteByJobId(Long jobId);
}
