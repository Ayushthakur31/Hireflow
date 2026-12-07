package com.hireflow.analytics.controller;

import com.hireflow.analytics.dto.AdminAnalyticsDto;
import com.hireflow.analytics.dto.CandidateAnalyticsDto;
import com.hireflow.analytics.dto.RecruiterAnalyticsDto;
import com.hireflow.analytics.service.AnalyticsService;
import com.hireflow.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Role-scoped recruitment analytics dashboards")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/candidate")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Get analytics summary for the authenticated candidate")
    public ResponseEntity<ApiResponse<CandidateAnalyticsDto>> getCandidateAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getCandidateAnalytics()));
    }

    @GetMapping("/recruiter")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Get company-scoped recruitment analytics for the authenticated recruiter")
    public ResponseEntity<ApiResponse<RecruiterAnalyticsDto>> getRecruiterAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getRecruiterAnalytics()));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get platform-wide analytics (Admin only)")
    public ResponseEntity<ApiResponse<AdminAnalyticsDto>> getAdminAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getAdminAnalytics()));
    }
}
