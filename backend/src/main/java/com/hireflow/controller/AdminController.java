package com.hireflow.controller;

import com.hireflow.application.dto.ApplicationDto;
import com.hireflow.company.dto.CompanyDto;
import com.hireflow.dto.AdminActionRequest;
import com.hireflow.dto.AdminDashboardDto;
import com.hireflow.dto.ApiResponse;
import com.hireflow.dto.PagedResponse;
import com.hireflow.dto.UserSummaryDto;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.Role;
import com.hireflow.job.dto.JobDto;
import com.hireflow.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin Governance", description = "Platform user, company verification, job moderation, and audit administration")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get platform overview statistics and recent admin audit logs")
    public ResponseEntity<ApiResponse<AdminDashboardDto>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard()));
    }

    @GetMapping("/users")
    @Operation(summary = "Search and filter platform users")
    public ResponseEntity<ApiResponse<PagedResponse<UserSummaryDto>>> listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AccountStatus accountStatus,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(keyword, role, accountStatus, pageable)));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user details by ID")
    public ResponseEntity<ApiResponse<UserSummaryDto>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getUserById(id)));
    }

    @PatchMapping("/users/{id}/activate")
    @Operation(summary = "Activate a user account")
    public ResponseEntity<ApiResponse<UserSummaryDto>> activateUser(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminActionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User account activated", adminService.activateUser(id, request)));
    }

    @PatchMapping("/users/{id}/deactivate")
    @Operation(summary = "Suspend/deactivate a user account (cannot self-deactivate)")
    public ResponseEntity<ApiResponse<UserSummaryDto>> deactivateUser(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminActionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User account deactivated", adminService.deactivateUser(id, request)));
    }

    @GetMapping("/companies")
    @Operation(summary = "List all companies with optional keyword and verification status filter")
    public ResponseEntity<ApiResponse<PagedResponse<CompanyDto>>> listCompanies(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CompanyVerificationStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listCompanies(keyword, status, pageable)));
    }

    @PatchMapping("/companies/{id}/verify")
    @Operation(summary = "Approve and verify a company")
    public ResponseEntity<ApiResponse<CompanyDto>> verifyCompany(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminActionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company verified", adminService.verifyCompany(id, request)));
    }

    @PatchMapping("/companies/{id}/reject")
    @Operation(summary = "Reject a company verification request")
    public ResponseEntity<ApiResponse<CompanyDto>> rejectCompany(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminActionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company verification rejected", adminService.rejectCompany(id, request)));
    }

    @GetMapping("/jobs")
    @Operation(summary = "Monitor all job postings across the platform")
    public ResponseEntity<ApiResponse<PagedResponse<JobDto>>> listJobs(
            @RequestParam(required = false) JobStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listJobs(status, pageable)));
    }

    @PatchMapping("/jobs/{id}/close")
    @Operation(summary = "Moderate and close a job posting")
    public ResponseEntity<ApiResponse<JobDto>> closeJob(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminActionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Job closed by administrator", adminService.closeJob(id, request)));
    }

    @GetMapping("/applications")
    @Operation(summary = "Monitor job applications across the platform")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationDto>>> listApplications(
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 20, sort = "appliedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listApplications(status, pageable)));
    }
}
