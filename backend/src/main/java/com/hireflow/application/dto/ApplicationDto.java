package com.hireflow.application.dto;

import com.hireflow.entity.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationDto {

    private Long id;
    private Long jobId;
    private String jobTitle;
    private Long companyId;
    private String companyName;
    private String jobLocation;
    private Long candidateId;
    private String candidateName;
    private String candidateEmail;
    private String candidateHeadline;
    private Integer candidateExperienceYears;
    private Long resumeId;
    private String coverLetter;
    private ApplicationStatus status;
    private String internalNotes;
    private Instant appliedAt;
    private Instant updatedAt;
    private List<ApplicationStatusHistoryDto> history;
}
