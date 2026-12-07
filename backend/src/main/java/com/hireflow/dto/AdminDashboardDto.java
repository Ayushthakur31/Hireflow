package com.hireflow.dto;

import com.hireflow.analytics.dto.AdminAnalyticsDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardDto {
    private AdminAnalyticsDto analytics;
    private List<AdminAuditLogDto> recentAuditLogs;
}
