package com.hireflow.job.controller;

import com.hireflow.dto.ApiResponse;
import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.WorkMode;
import com.hireflow.job.dto.CreateJobRequest;
import com.hireflow.job.dto.JobDto;
import com.hireflow.job.dto.UpdateJobRequest;
import com.hireflow.job.service.JobService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
@Tag(name = "Jobs", description = "Job posting lifecycle, search, filtering, and company-scoped management")
public class JobController {

    private final JobService jobService;

    @PostMapping
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Create a new job posting for the recruiter's company")
    public ResponseEntity<ApiResponse<JobDto>> createJob(@Valid @RequestBody CreateJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Job created successfully", jobService.createJob(request)));
    }

    @GetMapping
    @Operation(summary = "List published (OPEN) jobs with pagination and sorting")
    public ResponseEntity<ApiResponse<PagedResponse<JobDto>>> listPublishedJobs(
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.listPublishedJobs(pageable)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search and filter published jobs by title, skills, location, experience, salary, type, and work mode")
    public ResponseEntity<ApiResponse<PagedResponse<JobDto>>> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) List<String> skills,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) Integer minExperience,
            @RequestParam(required = false) Integer maxExperience,
            @RequestParam(required = false) BigDecimal minSalary,
            @RequestParam(required = false) BigDecimal maxSalary,
            @RequestParam(required = false) Long companyId,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.searchJobs(
                keyword, skills, location, employmentType, workMode,
                minExperience, maxExperience, minSalary, maxSalary, companyId, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get job details (public for OPEN jobs; scoped to company/Admin otherwise)")
    public ResponseEntity<ApiResponse<JobDto>> getJobById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJobById(id)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Update job posting details")
    public ResponseEntity<ApiResponse<JobDto>> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody UpdateJobRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Job updated", jobService.updateJob(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Archive a job posting")
    public ResponseEntity<ApiResponse<Void>> archiveJob(@PathVariable Long id) {
        jobService.archiveJob(id);
        return ResponseEntity.ok(ApiResponse.ok("Job archived", null));
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Publish a job posting (status -> OPEN)")
    public ResponseEntity<ApiResponse<JobDto>> publishJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Job published", jobService.publishJob(id)));
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Close a job posting (status -> CLOSED)")
    public ResponseEntity<ApiResponse<JobDto>> closeJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Job closed", jobService.closeJob(id)));
    }

    @GetMapping("/recruiter/me")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "List jobs created by the authenticated recruiter")
    public ResponseEntity<ApiResponse<PagedResponse<JobDto>>> getMyJobs(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getMyJobs(pageable)));
    }

    @GetMapping("/company/{companyId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "List all jobs belonging to a company (Recruiter of company or Admin)")
    public ResponseEntity<ApiResponse<PagedResponse<JobDto>>> getCompanyJobs(
            @PathVariable Long companyId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getCompanyJobs(companyId, pageable)));
    }
}
