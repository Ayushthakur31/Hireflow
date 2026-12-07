package com.hireflow.application.service;

import com.hireflow.application.dto.ApplicationDto;
import com.hireflow.application.dto.ApplicationStatusHistoryDto;
import com.hireflow.application.dto.ApplyJobRequest;
import com.hireflow.application.dto.UpdateApplicationStatusRequest;
import com.hireflow.application.dto.WithdrawApplicationRequest;
import com.hireflow.application.entity.Application;
import com.hireflow.application.entity.ApplicationStatusHistory;
import com.hireflow.application.mapper.ApplicationMapper;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.application.repository.ApplicationStatusHistoryRepository;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.service.CompanyService;
import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.NotificationType;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.job.entity.Job;
import com.hireflow.job.service.JobService;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.resume.repository.ResumeRepository;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final CandidateService candidateService;
    private final JobService jobService;
    private final CompanyService companyService;
    private final RecruiterRepository recruiterRepository;
    private final UserRepository userRepository;
    private final ResumeRepository resumeRepository;
    private final ApplicationStatusValidator statusValidator;
    private final ApplicationMapper applicationMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ApplicationDto apply(ApplyJobRequest request) {
        Candidate candidate = candidateService.getCurrentCandidate();
        Job job = jobService.findJobOrThrow(request.getJobId());

        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("Applications are only accepted for published open jobs");
        }
        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new BadRequestException("The application deadline for this job has passed");
        }
        if (applicationRepository.existsByJobIdAndCandidateId(job.getId(), candidate.getId())) {
            throw new DuplicateResourceException("You have already applied to this job");
        }

        Long effectiveResumeId = candidate.getActiveResumeId();
        if (request.getResumeId() != null) {
            effectiveResumeId = resumeRepository.findByIdAndCandidateId(request.getResumeId(), candidate.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected resume not found on your profile"))
                    .getId();
        }

        Application application = Application.builder()
                .job(job)
                .candidate(candidate)
                .resumeId(effectiveResumeId)
                .coverLetter(trimToNull(request.getCoverLetter()))
                .status(ApplicationStatus.APPLIED)
                .appliedAt(Instant.now())
                .build();
        application = applicationRepository.save(application);

        ApplicationStatusHistory initialHistory = recordHistory(
                application,
                null,
                ApplicationStatus.APPLIED,
                candidate.getUser(),
                "Application submitted");

        publishApplicationSubmittedEvents(application, job, candidate);

        return applicationMapper.toDto(application, false, List.of(initialHistory));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationDto> getMyApplications(Pageable pageable) {
        Candidate candidate = candidateService.getCurrentCandidate();
        Page<Application> page = applicationRepository.findByCandidateId(candidate.getId(), pageable);
        return PagedResponse.from(page.map(app -> applicationMapper.toDto(app, false, null)));
    }

    @Transactional(readOnly = true)
    public ApplicationDto getApplicationById(Long id) {
        Application application = findApplicationOrThrow(id);
        boolean includeInternalNotes = authorizeViewAccess(application);
        List<ApplicationStatusHistory> history = historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(id);
        return applicationMapper.toDto(application, includeInternalNotes, history);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationDto> getApplicationsForJob(
            Long jobId,
            ApplicationStatus status,
            Pageable pageable) {
        Job job = jobService.findJobOrThrow(jobId);
        companyService.assertCompanyManagementAccess(job.getCompany().getId());

        Page<Application> page = status != null
                ? applicationRepository.findByJobIdAndStatus(jobId, status, pageable)
                : applicationRepository.findByJobId(jobId, pageable);
        return PagedResponse.from(page.map(app -> applicationMapper.toDto(app, true, null)));
    }

    @Transactional
    public ApplicationDto updateStatus(Long id, UpdateApplicationStatusRequest request) {
        Application application = findApplicationOrThrow(id);
        companyService.assertCompanyManagementAccess(application.getJob().getCompany().getId());

        ApplicationStatus previousStatus = application.getStatus();
        statusValidator.validateRecruiterTransition(previousStatus, request.getStatus());

        application.setStatus(request.getStatus());
        if (request.getInternalNotes() != null) {
            application.setInternalNotes(trimToNull(request.getInternalNotes()));
        }
        application = applicationRepository.save(application);

        User actor = userRepository.findById(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));

        recordHistory(
                application,
                previousStatus,
                request.getStatus(),
                actor,
                trimToNull(request.getRemarks()));

        publishStatusChangeNotification(application, request.getStatus());

        List<ApplicationStatusHistory> history = historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(id);
        return applicationMapper.toDto(application, true, history);
    }

    @Transactional
    public ApplicationDto withdraw(Long id, WithdrawApplicationRequest request) {
        Application application = findApplicationOrThrow(id);
        Candidate candidate = candidateService.getCurrentCandidate();

        if (!application.getCandidate().getId().equals(candidate.getId())) {
            throw new ForbiddenException("You can only withdraw your own applications");
        }

        ApplicationStatus previousStatus = application.getStatus();
        statusValidator.validateCandidateWithdrawal(previousStatus);

        application.setStatus(ApplicationStatus.WITHDRAWN);
        application = applicationRepository.save(application);

        String remarks = request != null && request.getRemarks() != null && !request.getRemarks().isBlank()
                ? request.getRemarks().trim()
                : "Withdrawn by candidate";
        recordHistory(application, previousStatus, ApplicationStatus.WITHDRAWN, candidate.getUser(), remarks);

        List<ApplicationStatusHistory> history = historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(id);
        return applicationMapper.toDto(application, false, history);
    }

    @Transactional(readOnly = true)
    public List<ApplicationStatusHistoryDto> getHistory(Long id) {
        Application application = findApplicationOrThrow(id);
        authorizeViewAccess(application);
        return historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(id)
                .stream()
                .map(applicationMapper::toHistoryDto)
                .toList();
    }

    public Application findApplicationOrThrow(Long id) {
        return applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));
    }

    private boolean authorizeViewAccess(Application application) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.ADMIN) {
            return true;
        }
        if (currentUser.getRole() == Role.CANDIDATE) {
            if (!application.getCandidate().getUser().getId().equals(currentUser.getId())) {
                throw new ForbiddenException("You are not authorized to view this application");
            }
            return false;
        }
        if (currentUser.getRole() == Role.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (recruiter.getCompany() == null
                    || !recruiter.getCompany().getId().equals(application.getJob().getCompany().getId())) {
                throw new ForbiddenException("You are not authorized to view applications for another company");
            }
            return true;
        }
        throw new ForbiddenException("Access denied");
    }

    private ApplicationStatusHistory recordHistory(
            Application application,
            ApplicationStatus fromStatus,
            ApplicationStatus toStatus,
            User changedBy,
            String remarks) {
        ApplicationStatusHistory history = ApplicationStatusHistory.builder()
                .application(application)
                .fromStatus(fromStatus)
                .toStatus(toStatus)
                .changedBy(changedBy)
                .remarks(remarks)
                .changedAt(Instant.now())
                .build();
        return historyRepository.save(history);
    }

    private void publishApplicationSubmittedEvents(Application application, Job job, Candidate candidate) {
        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientUserId(candidate.getUser().getId())
                .recipientEmail(candidate.getUser().getEmail())
                .recipientName(candidate.getUser().getFullName())
                .type(NotificationType.APPLICATION_SUBMITTED)
                .title("Application submitted for " + job.getTitle())
                .message("Your application to " + job.getCompany().getName() + " for " + job.getTitle() + " has been received.")
                .referenceType("APPLICATION")
                .referenceId(application.getId())
                .sendEmail(true)
                .build());

        User recruiterUser = job.getRecruiter().getUser();
        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientUserId(recruiterUser.getId())
                .recipientEmail(recruiterUser.getEmail())
                .recipientName(recruiterUser.getFullName())
                .type(NotificationType.APPLICATION_SUBMITTED)
                .title("New applicant for " + job.getTitle())
                .message(candidate.getUser().getFullName() + " applied for " + job.getTitle() + ".")
                .referenceType("APPLICATION")
                .referenceId(application.getId())
                .sendEmail(false)
                .build());
    }

    private void publishStatusChangeNotification(Application application, ApplicationStatus newStatus) {
        User candidateUser = application.getCandidate().getUser();
        NotificationType type = switch (newStatus) {
            case SHORTLISTED -> NotificationType.APPLICATION_SHORTLISTED;
            case REJECTED -> NotificationType.APPLICATION_REJECTED;
            default -> NotificationType.APPLICATION_STATUS_UPDATED;
        };
        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientUserId(candidateUser.getId())
                .recipientEmail(candidateUser.getEmail())
                .recipientName(candidateUser.getFullName())
                .type(type)
                .title("Application status updated: " + application.getJob().getTitle())
                .message("Your application for " + application.getJob().getTitle()
                        + " at " + application.getJob().getCompany().getName()
                        + " is now " + newStatus.name().replace('_', ' ') + ".")
                .referenceType("APPLICATION")
                .referenceId(application.getId())
                .sendEmail(true)
                .build());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
