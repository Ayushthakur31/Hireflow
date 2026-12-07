package com.hireflow.analytics.dto;

import com.hireflow.entity.JobStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecruiterAnalyticsDto {
    private Long companyId;
    private String companyName;
    private long totalJobs;
    private long activeJobs;
    private long closedJobs;
    private long totalApplications;
    private long shortlistedCandidates;
    private long interviewsScheduled;
    private long upcomingInterviews;
    private long selectedCandidates;
    private double shortlistRatePercent;
    private double interviewRatePercent;
    private double offerRatePercent;
    private Map<String, Long> applicationsByStatus;
    private List<JobStatDto> jobStats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JobStatDto {
        private Long jobId;
        private String jobTitle;
        private JobStatus status;
        private long totalApplications;
        private long shortlistedCount;
        private long interviewCount;
        private long selectedCount;
    }
}
