package com.hireflow.interview.controller;

import com.hireflow.dto.ApiResponse;
import com.hireflow.dto.PagedResponse;
import com.hireflow.interview.dto.CancelInterviewRequest;
import com.hireflow.interview.dto.InterviewDto;
import com.hireflow.interview.dto.InterviewFeedbackRequest;
import com.hireflow.interview.dto.ScheduleInterviewRequest;
import com.hireflow.interview.dto.UpdateInterviewRequest;
import com.hireflow.interview.service.InterviewService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/interviews")
@RequiredArgsConstructor
@Tag(name = "Interviews", description = "Interview scheduling, rescheduling, cancellation, and structured evaluation feedback")
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping
    @PreAuthorize("hasRole('RECRUITER')")
    @Operation(summary = "Schedule an interview for a job application")
    public ResponseEntity<ApiResponse<InterviewDto>> scheduleInterview(
            @Valid @RequestBody ScheduleInterviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Interview scheduled", interviewService.scheduleInterview(request)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'RECRUITER')")
    @Operation(summary = "List interviews for current candidate or recruiter's company")
    public ResponseEntity<ApiResponse<PagedResponse<InterviewDto>>> getMyInterviews(
            @PageableDefault(size = 20, sort = "scheduledAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.getMyInterviews(pageable)));
    }

    @GetMapping("/upcoming")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'RECRUITER')")
    @Operation(summary = "List upcoming scheduled/rescheduled interviews")
    public ResponseEntity<ApiResponse<List<InterviewDto>>> getUpcomingInterviews() {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.getUpcomingInterviews()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get interview details")
    public ResponseEntity<ApiResponse<InterviewDto>> getInterviewById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.getInterviewById(id)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Reschedule or update interview details and status")
    public ResponseEntity<ApiResponse<InterviewDto>> updateInterview(
            @PathVariable Long id,
            @Valid @RequestBody UpdateInterviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Interview updated", interviewService.updateInterview(id, request)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Cancel an interview")
    public ResponseEntity<ApiResponse<InterviewDto>> cancelInterview(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelInterviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Interview cancelled", interviewService.cancelInterview(id, request)));
    }

    @PostMapping("/{id}/feedback")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "Submit or update interview feedback")
    public ResponseEntity<ApiResponse<InterviewDto.FeedbackDto>> submitFeedback(
            @PathVariable Long id,
            @Valid @RequestBody InterviewFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Feedback submitted", interviewService.submitFeedback(id, request)));
    }

    @GetMapping("/{id}/feedback")
    @PreAuthorize("hasAnyRole('RECRUITER', 'ADMIN')")
    @Operation(summary = "View interview feedback (Recruiter or Admin)")
    public ResponseEntity<ApiResponse<List<InterviewDto.FeedbackDto>>> getFeedback(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(interviewService.getFeedback(id)));
    }
}
