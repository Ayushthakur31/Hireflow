package com.hireflow.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeMatchResultDto {
    private Long jobId;
    private String jobTitle;
    private Long candidateId;
    private double overallMatchScore;
    private List<String> matchingSkills;
    private List<String> missingSkills;
    private Integer candidateExperienceYears;
    private Integer requiredExperienceYears;
    private String matchExplanation;
    private List<String> improvementSuggestions;
    private boolean advisoryOnly;
    private String disclaimer;
    private boolean aiGenerated;
    private String provider;
}
