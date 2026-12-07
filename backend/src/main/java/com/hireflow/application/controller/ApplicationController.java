package com.hireflow.application.controller;

import com.hireflow.application.dto.ApplicationDto;
import com.hireflow.application.dto.ApplicationStatusHistoryDto;
import com.hireflow.application.dto.ApplyJobRequest;
import com.hireflow.application.dto.UpdateApplicationStatusRequest;
import com.hireflow.application.dto.WithdrawApplicationRequest;
import com.hireflow.application.service.ApplicationService;
import com.hireflow.dto.ApiResponse;
import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.ApplicationStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
@Tag(name = "Applications", description = "Job application submission, tracking, withdrawal, and status audit workflow")
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Submit a job application (Candidate)")
    public ResponseEntity<ApiResponse<ApplicationDto>> apply(@Valid @RequestBody ApplyJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Application submitted successfully", applicationService.apply(request)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "View current candidate's submitted applications")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationDto>>> getMyApplications(
            @PageableDefault(size = 20, sort = "appliedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getMyApplications(pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get application details (scoped to applicant, company recruiter, or Admin)")
    public ResponseEntity<ApiResponse<ApplicationDto>> getApplicationById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getApplicationById(id)));
    }

    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "List applications for a specific job (company-scoped Recruiter or Admin)")
    public ResponseEntity<ApiResponse<PagedResponse<ApplicationDto>>> getApplicationsForJob(
            @PathVariable Long jobId,
            @RequestParam(required = false) ApplicationStatus status,
            @PageableDefault(size = 20, sort = "appliedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getApplicationsForJob(jobId, status, pageable)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Update application status and record history (Recruiter or Admin)")
    public ResponseEntity<ApiResponse<ApplicationDto>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Application status updated",
                applicationService.updateStatus(id, request)));
    }

    @PatchMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Withdraw own application when permitted")
    public ResponseEntity<ApiResponse<ApplicationDto>> withdraw(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) WithdrawApplicationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Application withdrawn",
                applicationService.withdraw(id, request)));
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "View status transition audit history for an application")
    public ResponseEntity<ApiResponse<List<ApplicationStatusHistoryDto>>> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(applicationService.getHistory(id)));
    }
}
