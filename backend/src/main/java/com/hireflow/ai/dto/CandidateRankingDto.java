package com.hireflow.ai.dto;

import com.hireflow.entity.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateRankingDto {
    private Long jobId;
    private String jobTitle;
    private boolean advisoryOnly;
    private boolean protectedAttributesExcluded;
    private String disclaimer;
    private boolean aiGenerated;
    private String provider;
    private List<RankedApplicant> rankedCandidates;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RankedApplicant {
        private int rank;
        private Long applicationId;
        private Long candidateId;
        private String candidateName;
        private String headline;
        private double matchScore;
        private List<String> matchingSkills;
        private List<String> missingSkills;
        private Integer relevantExperienceYears;
        private ApplicationStatus applicationStatus;
        private String explanation;
    }
}
