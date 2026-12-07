package com.hireflow.interview.dto;

import com.hireflow.entity.InterviewStatus;
import com.hireflow.entity.InterviewType;
import com.hireflow.entity.Recommendation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewDto {

    private Long id;
    private Long applicationId;
    private Long jobId;
    private String jobTitle;
    private Long companyId;
    private String companyName;
    private Long candidateId;
    private String candidateName;
    private String candidateEmail;
    private String title;
    private InterviewType interviewType;
    private Instant scheduledAt;
    private Integer durationMinutes;
    private String meetingLink;
    private String locationDetails;
    private String interviewerName;
    private String interviewerEmail;
    private InterviewStatus status;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FeedbackDto {
        private Long id;
        private Long interviewId;
        private Long submittedByUserId;
        private String submittedByName;
        private Integer technicalScore;
        private Integer communicationScore;
        private Integer problemSolvingScore;
        private Integer overallRating;
        private Recommendation recommendation;
        private String comments;
        private Instant createdAt;
        private Instant updatedAt;
    }
}
