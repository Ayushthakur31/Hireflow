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
public class AdminAnalyticsDto {
    private long totalUsers;
    private long totalCandidates;
    private long totalRecruiters;
    private long totalAdmins;
    private long totalCompanies;
    private long verifiedCompanies;
    private long pendingCompanyVerifications;
    private long rejectedCompanies;
    private long totalJobs;
    private long activeJobs;
    private long totalApplications;
    private Map<String, Long> applicationsByStatus;
    private List<DailyCountDto> userRegistrationTrends;
    private List<DailyCountDto> recruitmentActivityTrends;
}
