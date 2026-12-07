package com.hireflow.ai.controller;

import com.hireflow.ai.dto.AiCapabilitiesDto;
import com.hireflow.ai.dto.CandidateRankingDto;
import com.hireflow.ai.dto.GenerateInterviewQuestionsRequest;
import com.hireflow.ai.dto.GenerateJobDescriptionRequest;
import com.hireflow.ai.dto.GeneratedInterviewQuestionsDto;
import com.hireflow.ai.dto.GeneratedJobDescriptionDto;
import com.hireflow.ai.dto.ParsedResumeDto;
import com.hireflow.ai.dto.ResumeMatchRequest;
import com.hireflow.ai.dto.ResumeMatchResultDto;
import com.hireflow.ai.generator.InterviewQuestionGeneratorService;
import com.hireflow.ai.generator.JobDescriptionGeneratorService;
import com.hireflow.ai.matching.CandidateRankingService;
import com.hireflow.ai.matching.ResumeJobMatchingService;
import com.hireflow.ai.parser.ResumeParserService;
import com.hireflow.ai.service.AiCapabilityService;
import com.hireflow.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Tag(name = "AI Extension", description = "Advisory resume parsing, job matching, ranking, JD and interview question generation")
public class AiController {

    private final AiCapabilityService capabilityService;
    private final ResumeParserService resumeParserService;
    private final ResumeJobMatchingService matchingService;
    private final CandidateRankingService rankingService;
    private final JobDescriptionGeneratorService jdGeneratorService;
    private final InterviewQuestionGeneratorService questionGeneratorService;

    @GetMapping("/capabilities")
    @Operation(summary = "Inspect active AI provider mode, ethical guardrails, and supported features")
    public ResponseEntity<ApiResponse<AiCapabilitiesDto>> getCapabilities() {
        return ResponseEntity.ok(ApiResponse.ok(capabilityService.getCapabilities()));
    }

    @PostMapping("/resumes/{resumeId}/parse")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'ADMIN')")
    @Operation(summary = "Parse a stored PDF/DOCX resume for candidate review (does not overwrite profile)")
    public ResponseEntity<ApiResponse<ParsedResumeDto>> parseStoredResume(@PathVariable Long resumeId) {
        return ResponseEntity.ok(ApiResponse.ok(resumeParserService.parseStoredResume(resumeId)));
    }

    @PostMapping(value = "/resumes/parse-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Parse an uploaded PDF/DOCX resume for preview before saving")
    public ResponseEntity<ApiResponse<ParsedResumeDto>> parseUploadedResume(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.ok(resumeParserService.parseUploadedResume(file)));
    }

    @PostMapping("/match")
    @Operation(summary = "Calculate transparent resume-to-job match score and skill gap suggestions")
    public ResponseEntity<ApiResponse<ResumeMatchResultDto>> matchResumeToJob(
            @Valid @RequestBody ResumeMatchRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(matchingService.evaluateMatch(request)));
    }

    @GetMapping("/jobs/{jobId}/rank-candidates")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Explainable advisory ranking of applicants for an authorized job")
    public ResponseEntity<ApiResponse<CandidateRankingDto>> rankCandidates(@PathVariable Long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(rankingService.rankApplicantsForJob(jobId)));
    }

    @PostMapping("/jobs/generate-description")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Generate editable structured job description draft")
    public ResponseEntity<ApiResponse<GeneratedJobDescriptionDto>> generateJobDescription(
            @Valid @RequestBody GenerateJobDescriptionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(jdGeneratorService.generate(request)));
    }

    @PostMapping("/interviews/generate-questions")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Generate technical, behavioral, problem-solving, and situational interview questions")
    public ResponseEntity<ApiResponse<GeneratedInterviewQuestionsDto>> generateInterviewQuestions(
            @Valid @RequestBody GenerateInterviewQuestionsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(questionGeneratorService.generate(request)));
    }
}
