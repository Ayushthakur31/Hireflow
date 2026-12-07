package com.hireflow.application.mapper;

import com.hireflow.application.dto.ApplicationDto;
import com.hireflow.application.dto.ApplicationStatusHistoryDto;
import com.hireflow.application.entity.Application;
import com.hireflow.application.entity.ApplicationStatusHistory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApplicationMapper {

    public ApplicationDto toDto(Application app, boolean includeInternalNotes, List<ApplicationStatusHistory> history) {
        return ApplicationDto.builder()
                .id(app.getId())
                .jobId(app.getJob().getId())
                .jobTitle(app.getJob().getTitle())
                .companyId(app.getJob().getCompany().getId())
                .companyName(app.getJob().getCompany().getName())
                .jobLocation(app.getJob().getLocation())
                .candidateId(app.getCandidate().getId())
                .candidateName(app.getCandidate().getUser().getFullName())
                .candidateEmail(app.getCandidate().getUser().getEmail())
                .candidateHeadline(app.getCandidate().getHeadline())
                .candidateExperienceYears(app.getCandidate().getTotalExperienceYears())
                .resumeId(app.getResumeId())
                .coverLetter(app.getCoverLetter())
                .status(app.getStatus())
                .internalNotes(includeInternalNotes ? app.getInternalNotes() : null)
                .appliedAt(app.getAppliedAt())
                .updatedAt(app.getUpdatedAt())
                .history(history == null ? null : history.stream().map(this::toHistoryDto).toList())
                .build();
    }

    public ApplicationStatusHistoryDto toHistoryDto(ApplicationStatusHistory item) {
        return ApplicationStatusHistoryDto.builder()
                .id(item.getId())
                .fromStatus(item.getFromStatus())
                .toStatus(item.getToStatus())
                .changedByUserId(item.getChangedBy().getId())
                .changedByName(item.getChangedBy().getFullName())
                .changedByRole(item.getChangedBy().getRole())
                .remarks(item.getRemarks())
                .changedAt(item.getChangedAt())
                .build();
    }
}
