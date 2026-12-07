package com.hireflow.job.mapper;

import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.job.dto.JobDto;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JobMapper {

    public JobDto toDto(Job job, List<JobSkill> jobSkills) {
        List<String> required = jobSkills == null ? List.of() : jobSkills.stream()
                .filter(JobSkill::isRequired)
                .map(js -> js.getSkill().getName())
                .toList();
        List<String> preferred = jobSkills == null ? List.of() : jobSkills.stream()
                .filter(js -> !js.isRequired())
                .map(js -> js.getSkill().getName())
                .toList();

        return JobDto.builder()
                .id(job.getId())
                .companyId(job.getCompany().getId())
                .companyName(job.getCompany().getName())
                .companyLogoUrl(job.getCompany().getLogoUrl())
                .companyVerified(job.getCompany().getVerificationStatus() == CompanyVerificationStatus.VERIFIED)
                .recruiterId(job.getRecruiter().getId())
                .recruiterName(job.getRecruiter().getUser().getFullName())
                .title(job.getTitle())
                .description(job.getDescription())
                .responsibilities(job.getResponsibilities())
                .qualifications(job.getQualifications())
                .requiredSkills(required)
                .preferredSkills(preferred)
                .minExperienceYears(job.getMinExperienceYears())
                .maxExperienceYears(job.getMaxExperienceYears())
                .employmentType(job.getEmploymentType())
                .workMode(job.getWorkMode())
                .location(job.getLocation())
                .salaryMin(job.getSalaryMin())
                .salaryMax(job.getSalaryMax())
                .salaryCurrency(job.getSalaryCurrency())
                .openingsCount(job.getOpeningsCount())
                .applicationDeadline(job.getApplicationDeadline())
                .status(job.getStatus())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }
}
