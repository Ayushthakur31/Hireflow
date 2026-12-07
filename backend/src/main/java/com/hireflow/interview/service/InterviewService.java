package com.hireflow.interview.service;

import com.hireflow.application.entity.Application;
import com.hireflow.application.entity.ApplicationStatusHistory;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.application.repository.ApplicationStatusHistoryRepository;
import com.hireflow.application.service.ApplicationService;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.service.CompanyService;
import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.InterviewStatus;
import com.hireflow.entity.InterviewType;
import com.hireflow.entity.NotificationType;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.InvalidStateTransitionException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.interview.dto.CancelInterviewRequest;
import com.hireflow.interview.dto.InterviewDto;
import com.hireflow.interview.dto.InterviewFeedbackRequest;
import com.hireflow.interview.dto.ScheduleInterviewRequest;
import com.hireflow.interview.dto.UpdateInterviewRequest;
import com.hireflow.interview.entity.Interview;
import com.hireflow.interview.entity.InterviewFeedback;
import com.hireflow.interview.mapper.InterviewMapper;
import com.hireflow.interview.repository.InterviewFeedbackRepository;
import com.hireflow.interview.repository.InterviewRepository;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.recruiter.service.RecruiterService;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InterviewService {

    private static final Set<InterviewStatus> ACTIVE_UPCOMING_STATUSES =
            EnumSet.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED);

    private static final Set<ApplicationStatus> SCHEDULABLE_APPLICATION_STATUSES =
            EnumSet.of(
                    ApplicationStatus.APPLIED,
                    ApplicationStatus.UNDER_REVIEW,
                    ApplicationStatus.SHORTLISTED,
                    ApplicationStatus.INTERVIEW_SCHEDULED);

    private final InterviewRepository interviewRepository;
    private final InterviewFeedbackRepository feedbackRepository;
    private final ApplicationService applicationService;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final CandidateService candidateService;
    private final RecruiterService recruiterService;
    private final RecruiterRepository recruiterRepository;
    private final CompanyService companyService;
    private final UserRepository userRepository;
    private final InterviewMapper interviewMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public InterviewDto scheduleInterview(ScheduleInterviewRequest request) {
        Recruiter recruiter = recruiterService.getCurrentRecruiterWithCompany();
        Application application = applicationService.findApplicationOrThrow(request.getApplicationId());
        companyService.assertCompanyManagementAccess(application.getJob().getCompany().getId());

        if (!SCHEDULABLE_APPLICATION_STATUSES.contains(application.getStatus())) {
            throw new InvalidStateTransitionException(
                    "Cannot schedule interview for application in status " + application.getStatus());
        }
        if (request.getScheduledAt().isBefore(Instant.now())) {
            throw new BadRequestException("Interview must be scheduled in the future");
        }
        if (request.getInterviewType() == InterviewType.ONLINE
                && (request.getMeetingLink() == null || request.getMeetingLink().isBlank())) {
            throw new BadRequestException("Meeting link is required for ONLINE interviews");
        }

        Interview interview = Interview.builder()
                .application(application)
                .scheduledByRecruiter(recruiter)
                .title(request.getTitle().trim())
                .interviewType(request.getInterviewType())
                .scheduledAt(request.getScheduledAt())
                .durationMinutes(request.getDurationMinutes() != null ? request.getDurationMinutes() : 60)
                .meetingLink(trimToNull(request.getMeetingLink()))
                .locationDetails(trimToNull(request.getLocationDetails()))
                .interviewerName(request.getInterviewerName().trim())
                .interviewerEmail(trimToNull(request.getInterviewerEmail()))
                .status(InterviewStatus.SCHEDULED)
                .notes(trimToNull(request.getNotes()))
                .build();
        interview = interviewRepository.save(interview);

        if (application.getStatus() != ApplicationStatus.INTERVIEW_SCHEDULED) {
            ApplicationStatus previous = application.getStatus();
            application.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
            applicationRepository.save(application);
            historyRepository.save(ApplicationStatusHistory.builder()
                    .application(application)
                    .fromStatus(previous)
                    .toStatus(ApplicationStatus.INTERVIEW_SCHEDULED)
                    .changedBy(recruiter.getUser())
                    .remarks("Interview scheduled: " + interview.getTitle())
                    .changedAt(Instant.now())
                    .build());
        }

        publishInterviewEvent(
                interview,
                NotificationType.INTERVIEW_SCHEDULED,
                "Interview scheduled: " + interview.getTitle(),
                "Your interview for " + application.getJob().getTitle() + " at "
                        + application.getJob().getCompany().getName() + " is scheduled for "
                        + interview.getScheduledAt() + ".");

        return interviewMapper.toDto(interview, true);
    }

    @Transactional(readOnly = true)
    public InterviewDto getInterviewById(Long id) {
        Interview interview = findInterviewOrThrow(id);
        boolean includeNotes = authorizeView(interview);
        return interviewMapper.toDto(interview, includeNotes);
    }

    @Transactional(readOnly = true)
    public PagedResponse<InterviewDto> getMyInterviews(Pageable pageable) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.CANDIDATE) {
            Candidate candidate = candidateService.getCurrentCandidate();
            Page<Interview> page = interviewRepository.findByApplicationCandidateId(candidate.getId(), pageable);
            return PagedResponse.from(page.map(i -> interviewMapper.toDto(i, false)));
        }
        if (currentUser.getRole() == Role.RECRUITER) {
            Recruiter recruiter = recruiterService.getCurrentRecruiterWithCompany();
            Page<Interview> page = interviewRepository.findByApplicationJobCompanyId(
                    recruiter.getCompany().getId(), pageable);
            return PagedResponse.from(page.map(i -> interviewMapper.toDto(i, true)));
        }
        throw new ForbiddenException("Use company or admin endpoints to inspect interviews");
    }

    @Transactional(readOnly = true)
    public List<InterviewDto> getUpcomingInterviews() {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        Instant now = Instant.now();
        if (currentUser.getRole() == Role.CANDIDATE) {
            Candidate candidate = candidateService.getCurrentCandidate();
            return interviewRepository
                    .findByApplicationCandidateIdAndStatusInAndScheduledAtAfterOrderByScheduledAtAsc(
                            candidate.getId(), ACTIVE_UPCOMING_STATUSES, now)
                    .stream()
                    .map(i -> interviewMapper.toDto(i, false))
                    .toList();
        }
        if (currentUser.getRole() == Role.RECRUITER) {
            Recruiter recruiter = recruiterService.getCurrentRecruiterWithCompany();
            return interviewRepository
                    .findByApplicationJobCompanyIdAndStatusInAndScheduledAtAfterOrderByScheduledAtAsc(
                            recruiter.getCompany().getId(), ACTIVE_UPCOMING_STATUSES, now)
                    .stream()
                    .map(i -> interviewMapper.toDto(i, true))
                    .toList();
        }
        throw new ForbiddenException("Upcoming interviews view is scoped to candidates and recruiters");
    }

    @Transactional
    public InterviewDto updateInterview(Long id, UpdateInterviewRequest request) {
        Interview interview = findInterviewOrThrow(id);
        companyService.assertCompanyManagementAccess(interview.getApplication().getJob().getCompany().getId());

        if (interview.getStatus() == InterviewStatus.CANCELLED || interview.getStatus() == InterviewStatus.COMPLETED) {
            throw new InvalidStateTransitionException(
                    "Cannot modify an interview that is already " + interview.getStatus());
        }

        boolean rescheduled = false;
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            interview.setTitle(request.getTitle().trim());
        }
        if (request.getInterviewType() != null) {
            interview.setInterviewType(request.getInterviewType());
        }
        if (request.getScheduledAt() != null && !request.getScheduledAt().equals(interview.getScheduledAt())) {
            if (request.getScheduledAt().isBefore(Instant.now())) {
                throw new BadRequestException("Rescheduled interview time must be in the future");
            }
            interview.setScheduledAt(request.getScheduledAt());
            rescheduled = true;
        }
        if (request.getDurationMinutes() != null) {
            interview.setDurationMinutes(request.getDurationMinutes());
        }
        if (request.getMeetingLink() != null) {
            interview.setMeetingLink(trimToNull(request.getMeetingLink()));
        }
        if (request.getLocationDetails() != null) {
            interview.setLocationDetails(trimToNull(request.getLocationDetails()));
        }
        if (request.getInterviewerName() != null && !request.getInterviewerName().isBlank()) {
            interview.setInterviewerName(request.getInterviewerName().trim());
        }
        if (request.getInterviewerEmail() != null) {
            interview.setInterviewerEmail(trimToNull(request.getInterviewerEmail()));
        }
        if (request.getNotes() != null) {
            interview.setNotes(trimToNull(request.getNotes()));
        }

        if (request.getStatus() != null) {
            validateStatusTransition(interview.getStatus(), request.getStatus());
            interview.setStatus(request.getStatus());
        } else if (rescheduled) {
            interview.setStatus(InterviewStatus.RESCHEDULED);
        }

        interview = interviewRepository.save(interview);

        if (rescheduled || interview.getStatus() == InterviewStatus.RESCHEDULED) {
            publishInterviewEvent(
                    interview,
                    NotificationType.INTERVIEW_RESCHEDULED,
                    "Interview rescheduled: " + interview.getTitle(),
                    "Your interview for " + interview.getApplication().getJob().getTitle()
                            + " has been rescheduled to " + interview.getScheduledAt() + ".");
        }

        return interviewMapper.toDto(interview, true);
    }

    @Transactional
    public InterviewDto cancelInterview(Long id, CancelInterviewRequest request) {
        Interview interview = findInterviewOrThrow(id);
        companyService.assertCompanyManagementAccess(interview.getApplication().getJob().getCompany().getId());

        if (interview.getStatus() == InterviewStatus.CANCELLED || interview.getStatus() == InterviewStatus.COMPLETED) {
            throw new InvalidStateTransitionException(
                    "Cannot cancel an interview that is already " + interview.getStatus());
        }

        interview.setStatus(InterviewStatus.CANCELLED);
        if (request != null && request.getReason() != null && !request.getReason().isBlank()) {
            String reasonNote = "Cancellation reason: " + request.getReason().trim();
            interview.setNotes(interview.getNotes() == null ? reasonNote : interview.getNotes() + "\n" + reasonNote);
        }
        interview = interviewRepository.save(interview);

        publishInterviewEvent(
                interview,
                NotificationType.INTERVIEW_CANCELLED,
                "Interview cancelled: " + interview.getTitle(),
                "Your interview for " + interview.getApplication().getJob().getTitle()
                        + " at " + interview.getApplication().getJob().getCompany().getName()
                        + " has been cancelled.");

        return interviewMapper.toDto(interview, true);
    }

    @Transactional
    public InterviewDto.FeedbackDto submitFeedback(Long interviewId, InterviewFeedbackRequest request) {
        Interview interview = findInterviewOrThrow(interviewId);
        companyService.assertCompanyManagementAccess(interview.getApplication().getJob().getCompany().getId());

        if (interview.getStatus() == InterviewStatus.CANCELLED) {
            throw new InvalidStateTransitionException("Cannot submit feedback for a cancelled interview");
        }

        Long currentUserId = SecurityUtils.getCurrentUserId();
        User reviewer = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));

        InterviewFeedback feedback = feedbackRepository
                .findByInterviewIdAndSubmittedByUserId(interviewId, currentUserId)
                .orElseGet(() -> InterviewFeedback.builder()
                        .interview(interview)
                        .submittedByUser(reviewer)
                        .build());

        feedback.setTechnicalScore(request.getTechnicalScore());
        feedback.setCommunicationScore(request.getCommunicationScore());
        feedback.setProblemSolvingScore(request.getProblemSolvingScore());
        feedback.setOverallRating(request.getOverallRating());
        feedback.setRecommendation(request.getRecommendation());
        feedback.setComments(trimToNull(request.getComments()));

        return interviewMapper.toFeedbackDto(feedbackRepository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<InterviewDto.FeedbackDto> getFeedback(Long interviewId) {
        Interview interview = findInterviewOrThrow(interviewId);
        companyService.assertCompanyManagementAccess(interview.getApplication().getJob().getCompany().getId());
        return feedbackRepository.findByInterviewIdOrderByCreatedAtDesc(interviewId)
                .stream()
                .map(interviewMapper::toFeedbackDto)
                .toList();
    }

    private Interview findInterviewOrThrow(Long id) {
        return interviewRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + id));
    }

    private boolean authorizeView(Interview interview) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.ADMIN) {
            return true;
        }
        if (currentUser.getRole() == Role.CANDIDATE) {
            if (!interview.getApplication().getCandidate().getUser().getId().equals(currentUser.getId())) {
                throw new ForbiddenException("You are not authorized to view this interview");
            }
            return false;
        }
        if (currentUser.getRole() == Role.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (recruiter.getCompany() == null
                    || !recruiter.getCompany().getId().equals(interview.getApplication().getJob().getCompany().getId())) {
                throw new ForbiddenException("You are not authorized to view interviews for another company");
            }
            return true;
        }
        throw new ForbiddenException("Access denied");
    }

    private void validateStatusTransition(InterviewStatus current, InterviewStatus target) {
        if (current == target) {
            return;
        }
        if (current == InterviewStatus.CANCELLED || current == InterviewStatus.COMPLETED) {
            throw new InvalidStateTransitionException(
                    "Invalid interview status transition from " + current + " to " + target);
        }
    }

    private void publishInterviewEvent(Interview interview, NotificationType type, String title, String message) {
        User candidateUser = interview.getApplication().getCandidate().getUser();
        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientUserId(candidateUser.getId())
                .recipientEmail(candidateUser.getEmail())
                .recipientName(candidateUser.getFullName())
                .type(type)
                .title(title)
                .message(message)
                .referenceType("INTERVIEW")
                .referenceId(interview.getId())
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
