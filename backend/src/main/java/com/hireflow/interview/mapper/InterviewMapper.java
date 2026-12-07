package com.hireflow.interview.mapper;

import com.hireflow.interview.dto.InterviewDto;
import com.hireflow.interview.entity.Interview;
import com.hireflow.interview.entity.InterviewFeedback;
import org.springframework.stereotype.Component;

@Component
public class InterviewMapper {

    public InterviewDto toDto(Interview interview, boolean includeInternalNotes) {
        return InterviewDto.builder()
                .id(interview.getId())
                .applicationId(interview.getApplication().getId())
                .jobId(interview.getApplication().getJob().getId())
                .jobTitle(interview.getApplication().getJob().getTitle())
                .companyId(interview.getApplication().getJob().getCompany().getId())
                .companyName(interview.getApplication().getJob().getCompany().getName())
                .candidateId(interview.getApplication().getCandidate().getId())
                .candidateName(interview.getApplication().getCandidate().getUser().getFullName())
                .candidateEmail(interview.getApplication().getCandidate().getUser().getEmail())
                .title(interview.getTitle())
                .interviewType(interview.getInterviewType())
                .scheduledAt(interview.getScheduledAt())
                .durationMinutes(interview.getDurationMinutes())
                .meetingLink(interview.getMeetingLink())
                .locationDetails(interview.getLocationDetails())
                .interviewerName(interview.getInterviewerName())
                .interviewerEmail(interview.getInterviewerEmail())
                .status(interview.getStatus())
                .notes(includeInternalNotes ? interview.getNotes() : null)
                .createdAt(interview.getCreatedAt())
                .updatedAt(interview.getUpdatedAt())
                .build();
    }

    public InterviewDto.FeedbackDto toFeedbackDto(InterviewFeedback feedback) {
        return InterviewDto.FeedbackDto.builder()
                .id(feedback.getId())
                .interviewId(feedback.getInterview().getId())
                .submittedByUserId(feedback.getSubmittedByUser().getId())
                .submittedByName(feedback.getSubmittedByUser().getFullName())
                .technicalScore(feedback.getTechnicalScore())
                .communicationScore(feedback.getCommunicationScore())
                .problemSolvingScore(feedback.getProblemSolvingScore())
                .overallRating(feedback.getOverallRating())
                .recommendation(feedback.getRecommendation())
                .comments(feedback.getComments())
                .createdAt(feedback.getCreatedAt())
                .updatedAt(feedback.getUpdatedAt())
                .build();
    }
}
