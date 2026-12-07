package com.hireflow.candidate.controller;

import com.hireflow.candidate.dto.CandidateCertificationRequest;
import com.hireflow.candidate.dto.CandidateEducationRequest;
import com.hireflow.candidate.dto.CandidateExperienceRequest;
import com.hireflow.candidate.dto.CandidateProfileDto;
import com.hireflow.candidate.dto.CandidateProjectRequest;
import com.hireflow.candidate.dto.CandidateSkillRequest;
import com.hireflow.candidate.dto.UpdateCandidateProfileRequest;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/candidates")
@RequiredArgsConstructor
@Tag(name = "Candidates", description = "Candidate profile, skills, education, experience, projects, and certifications")
public class CandidateController {

    private final CandidateService candidateService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Get current candidate's complete profile")
    public ResponseEntity<ApiResponse<CandidateProfileDto>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.ok(candidateService.getMyProfile()));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Update current candidate's profile details and social/portfolio links")
    public ResponseEntity<ApiResponse<CandidateProfileDto>> updateMyProfile(
            @Valid @RequestBody UpdateCandidateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Candidate profile updated", candidateService.updateMyProfile(request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "View candidate profile by ID (Recruiter or Admin)")
    public ResponseEntity<ApiResponse<CandidateProfileDto>> getCandidateById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(candidateService.getProfileById(id)));
    }

    // --- Skills ---

    @PostMapping("/me/skills")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Add or update a skill on current candidate's profile")
    public ResponseEntity<ApiResponse<CandidateProfileDto.SkillItemDto>> addSkill(
            @Valid @RequestBody CandidateSkillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Skill saved", candidateService.addOrUpdateSkill(request)));
    }

    @PutMapping("/me/skills")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Replace all skills on current candidate's profile")
    public ResponseEntity<ApiResponse<List<CandidateProfileDto.SkillItemDto>>> replaceSkills(
            @Valid @RequestBody List<@Valid CandidateSkillRequest> requests) {
        return ResponseEntity.ok(ApiResponse.ok("Skills updated", candidateService.replaceSkills(requests)));
    }

    @DeleteMapping("/me/skills/{skillId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Remove a skill from current candidate's profile")
    public ResponseEntity<ApiResponse<Void>> removeSkill(@PathVariable Long skillId) {
        candidateService.removeSkill(skillId);
        return ResponseEntity.ok(ApiResponse.ok("Skill removed", null));
    }

    // --- Education ---

    @PostMapping("/me/education")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Add education entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.EducationItemDto>> addEducation(
            @Valid @RequestBody CandidateEducationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Education added", candidateService.addEducation(request)));
    }

    @PutMapping("/me/education/{eduId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Update education entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.EducationItemDto>> updateEducation(
            @PathVariable Long eduId,
            @Valid @RequestBody CandidateEducationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Education updated", candidateService.updateEducation(eduId, request)));
    }

    @DeleteMapping("/me/education/{eduId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Delete education entry")
    public ResponseEntity<ApiResponse<Void>> deleteEducation(@PathVariable Long eduId) {
        candidateService.deleteEducation(eduId);
        return ResponseEntity.ok(ApiResponse.ok("Education deleted", null));
    }

    // --- Experience ---

    @PostMapping("/me/experience")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Add work experience entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.ExperienceItemDto>> addExperience(
            @Valid @RequestBody CandidateExperienceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Experience added", candidateService.addExperience(request)));
    }

    @PutMapping("/me/experience/{expId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Update work experience entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.ExperienceItemDto>> updateExperience(
            @PathVariable Long expId,
            @Valid @RequestBody CandidateExperienceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Experience updated", candidateService.updateExperience(expId, request)));
    }

    @DeleteMapping("/me/experience/{expId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Delete work experience entry")
    public ResponseEntity<ApiResponse<Void>> deleteExperience(@PathVariable Long expId) {
        candidateService.deleteExperience(expId);
        return ResponseEntity.ok(ApiResponse.ok("Experience deleted", null));
    }

    // --- Projects ---

    @PostMapping("/me/projects")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Add project entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.ProjectItemDto>> addProject(
            @Valid @RequestBody CandidateProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Project added", candidateService.addProject(request)));
    }

    @PutMapping("/me/projects/{projectId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Update project entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.ProjectItemDto>> updateProject(
            @PathVariable Long projectId,
            @Valid @RequestBody CandidateProjectRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Project updated", candidateService.updateProject(projectId, request)));
    }

    @DeleteMapping("/me/projects/{projectId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Delete project entry")
    public ResponseEntity<ApiResponse<Void>> deleteProject(@PathVariable Long projectId) {
        candidateService.deleteProject(projectId);
        return ResponseEntity.ok(ApiResponse.ok("Project deleted", null));
    }

    // --- Certifications ---

    @PostMapping("/me/certifications")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Add certification entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.CertificationItemDto>> addCertification(
            @Valid @RequestBody CandidateCertificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Certification added", candidateService.addCertification(request)));
    }

    @PutMapping("/me/certifications/{certId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Update certification entry")
    public ResponseEntity<ApiResponse<CandidateProfileDto.CertificationItemDto>> updateCertification(
            @PathVariable Long certId,
            @Valid @RequestBody CandidateCertificationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Certification updated", candidateService.updateCertification(certId, request)));
    }

    @DeleteMapping("/me/certifications/{certId}")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Delete certification entry")
    public ResponseEntity<ApiResponse<Void>> deleteCertification(@PathVariable Long certId) {
        candidateService.deleteCertification(certId);
        return ResponseEntity.ok(ApiResponse.ok("Certification deleted", null));
    }
}
