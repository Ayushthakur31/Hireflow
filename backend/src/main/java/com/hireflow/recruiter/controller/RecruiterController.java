package com.hireflow.recruiter.controller;

import com.hireflow.dto.ApiResponse;
import com.hireflow.recruiter.dto.AssociateCompanyRequest;
import com.hireflow.recruiter.dto.RecruiterProfileDto;
import com.hireflow.recruiter.dto.RecruiterProfileRequest;
import com.hireflow.recruiter.dto.UpdateDesignationRequest;
import com.hireflow.recruiter.service.RecruiterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recruiters")
@RequiredArgsConstructor
@Tag(name = "Recruiters", description = "Recruiter profile, designation, and company association management")
public class RecruiterController {

    private final RecruiterService recruiterService;

    @PostMapping
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Create recruiter profile for current authenticated recruiter")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> createProfile(
            @Valid @RequestBody RecruiterProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Recruiter profile created", recruiterService.createProfile(request)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Get current recruiter's profile and linked company")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.ok(recruiterService.getMyProfile()));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Update current recruiter's profile details")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> updateMyProfile(
            @Valid @RequestBody RecruiterProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Recruiter profile updated", recruiterService.updateMyProfile(request)));
    }

    @PatchMapping("/me/designation")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Update recruiter designation (job title) and department")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> updateDesignation(
            @Valid @RequestBody UpdateDesignationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Designation updated", recruiterService.updateDesignation(request)));
    }

    @PatchMapping("/me/company")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Associate current recruiter with a company")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> associateCompany(
            @Valid @RequestBody AssociateCompanyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Recruiter associated with company",
                recruiterService.associateWithCompany(request)));
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "List recruiters belonging to the current recruiter's company")
    public ResponseEntity<ApiResponse<List<RecruiterProfileDto>>> getMyCompanyRecruiters() {
        return ResponseEntity.ok(ApiResponse.ok(recruiterService.getMyCompanyRecruiters()));
    }

    @GetMapping("/company/{companyId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "List recruiters belonging to a specific company")
    public ResponseEntity<ApiResponse<List<RecruiterProfileDto>>> getCompanyRecruiters(@PathVariable Long companyId) {
        return ResponseEntity.ok(ApiResponse.ok(recruiterService.getRecruitersByCompany(companyId)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Get recruiter profile by ID (scoped to own company or Admin)")
    public ResponseEntity<ApiResponse<RecruiterProfileDto>> getRecruiterById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(recruiterService.getRecruiterById(id)));
    }
}
