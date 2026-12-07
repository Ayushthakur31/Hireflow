package com.hireflow.company.controller;

import com.hireflow.company.dto.CompanyDto;
import com.hireflow.company.dto.CompanyRequest;
import com.hireflow.company.dto.CompanyVerificationDto;
import com.hireflow.company.dto.UpdateCompanyLogoRequest;
import com.hireflow.company.service.CompanyService;
import com.hireflow.dto.ApiResponse;
import com.hireflow.dto.PagedResponse;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
@Tag(name = "Companies", description = "Company profile management, logo updates, and verification requests")
public class CompanyController {

    private final CompanyService companyService;

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Create a new company profile")
    public ResponseEntity<ApiResponse<CompanyDto>> createCompany(@Valid @RequestBody CompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Company created", companyService.createCompany(request)));
    }

    @GetMapping
    @Operation(summary = "List companies with optional keyword and verification filter")
    public ResponseEntity<ApiResponse<PagedResponse<CompanyDto>>> listCompanies(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "false") boolean verifiedOnly,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.listCompanies(keyword, verifiedOnly, pageable)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Get the authenticated recruiter's company profile")
    public ResponseEntity<ApiResponse<CompanyDto>> getMyCompany() {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getMyCompany()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get company details by ID")
    public ResponseEntity<ApiResponse<CompanyDto>> getCompanyById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getCompanyById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Update company details")
    public ResponseEntity<ApiResponse<CompanyDto>> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody CompanyRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company updated", companyService.updateCompany(id, request)));
    }

    @PatchMapping("/{id}/logo")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Update company logo URL")
    public ResponseEntity<ApiResponse<CompanyDto>> updateCompanyLogo(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCompanyLogoRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company logo updated", companyService.updateCompanyLogo(id, request)));
    }

    @PostMapping("/{id}/verification-request")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Submit or resubmit company verification request")
    public ResponseEntity<ApiResponse<CompanyVerificationDto>> submitVerificationRequest(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Verification request submitted",
                companyService.submitVerificationRequest(id)));
    }

    @GetMapping("/{id}/verification-status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "View company verification status")
    public ResponseEntity<ApiResponse<CompanyVerificationDto>> getVerificationStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(companyService.getVerificationStatus(id)));
    }
}
