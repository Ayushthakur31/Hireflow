package com.hireflow.analytics.dto;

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
public class CandidateAnalyticsDto {
    private long totalApplications;
    private long underReviewApplications;
    private long shortlistedApplications;
    private long interviewScheduledApplications;
    private long selectedApplications;
    private long rejectedApplications;
    private long upcomingInterviews;
    private Map<String, Long> applicationsByStatus;
    private List<DailyCountDto> applicationActivity;
}
