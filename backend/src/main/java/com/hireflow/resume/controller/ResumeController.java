package com.hireflow.resume.controller;

import com.hireflow.dto.ApiResponse;
import com.hireflow.resume.dto.ResumeDto;
import com.hireflow.resume.service.ResumeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
@Tag(name = "Resumes", description = "Secure PDF/DOCX resume upload, primary selection, download, and deletion")
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Upload a PDF or DOCX resume (max 5MB)")
    public ResponseEntity<ApiResponse<ResumeDto>> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "true") boolean setAsPrimary) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Resume uploaded successfully", resumeService.uploadResume(file, setAsPrimary)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "List all resumes uploaded by the current candidate")
    public ResponseEntity<ApiResponse<List<ResumeDto>>> getMyResumes() {
        return ResponseEntity.ok(ApiResponse.ok(resumeService.getMyResumes()));
    }

    @PatchMapping("/{id}/primary")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Set a resume as primary active resume")
    public ResponseEntity<ApiResponse<ResumeDto>> setPrimary(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Primary resume updated", resumeService.setPrimaryResume(id)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Download resume securely (owner, applicant's company recruiter, or Admin)")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id) {
        ResumeService.ResumeDownload download = resumeService.downloadResume(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.metadata().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + download.metadata().getOriginalFilename() + "\"")
                .body(download.resource());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'ADMIN')")
    @Operation(summary = "Delete an unreferenced resume")
    public ResponseEntity<ApiResponse<Void>> deleteResume(@PathVariable Long id) {
        resumeService.deleteResume(id);
        return ResponseEntity.ok(ApiResponse.ok("Resume deleted", null));
    }
}
