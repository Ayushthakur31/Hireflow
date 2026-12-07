package com.hireflow.job.dto;

import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.WorkMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobDto {

    private Long id;
    private Long companyId;
    private String companyName;
    private String companyLogoUrl;
    private boolean companyVerified;
    private Long recruiterId;
    private String recruiterName;
    private String title;
    private String description;
    private String responsibilities;
    private String qualifications;
    private List<String> requiredSkills;
    private List<String> preferredSkills;
    private Integer minExperienceYears;
    private Integer maxExperienceYears;
    private EmploymentType employmentType;
    private WorkMode workMode;
    private String location;
    private BigDecimal salaryMin;
    private BigDecimal salaryMax;
    private String salaryCurrency;
    private Integer openingsCount;
    private LocalDate applicationDeadline;
    private JobStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
