package com.hireflow.application.service;

import com.hireflow.application.dto.ApplicationDto;
import com.hireflow.application.dto.ApplyJobRequest;
import com.hireflow.application.dto.UpdateApplicationStatusRequest;
import com.hireflow.application.entity.Application;
import com.hireflow.application.entity.ApplicationStatusHistory;
import com.hireflow.application.mapper.ApplicationMapper;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.application.repository.ApplicationStatusHistoryRepository;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.entity.Company;
import com.hireflow.company.service.CompanyService;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.InvalidStateTransitionException;
import com.hireflow.job.entity.Job;
import com.hireflow.job.service.JobService;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.resume.repository.ResumeRepository;
import com.hireflow.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceAndValidatorTest {

    @Mock private ApplicationRepository applicationRepository;
    @Mock private ApplicationStatusHistoryRepository historyRepository;
    @Mock private CandidateService candidateService;
    @Mock private JobService jobService;
    @Mock private CompanyService companyService;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private UserRepository userRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private ApplicationStatusValidator validator;
    private ApplicationService applicationService;
    private Candidate candidate;
    private Job openJob;
    private User recruiterUser;

    @BeforeEach
    void setUp() {
        validator = new ApplicationStatusValidator();
        applicationService = new ApplicationService(
                applicationRepository, historyRepository, candidateService, jobService,
                companyService, recruiterRepository, userRepository, resumeRepository,
                validator, new ApplicationMapper(), eventPublisher);

        User candUser = User.builder()
                .id(11L).email("cand@test.com").fullName("Candidate One")
                .passwordHash("h").role(Role.CANDIDATE).accountStatus(AccountStatus.ACTIVE).build();
        candidate = Candidate.builder().id(101L).user(candUser).activeResumeId(500L).totalExperienceYears(2).build();

        recruiterUser = User.builder()
                .id(22L).email("rec@test.com").fullName("Recruiter One")
                .passwordHash("h").role(Role.RECRUITER).accountStatus(AccountStatus.ACTIVE).build();
        Company company = Company.builder().id(5L).name("Acme").slug("acme").build();
        Recruiter recruiter = Recruiter.builder().id(202L).user(recruiterUser).company(company).build();

        openJob = Job.builder()
                .id(300L)
                .title("Backend Developer")
                .company(company)
                .recruiter(recruiter)
                .status(JobStatus.OPEN)
                .applicationDeadline(LocalDate.now().plusDays(10))
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void apply_success_savesApplicationHistoryAndEvents() {
        ApplyJobRequest req = new ApplyJobRequest();
        req.setJobId(300L);
        req.setCoverLetter("Excited to join.");

        when(candidateService.getCurrentCandidate()).thenReturn(candidate);
        when(jobService.findJobOrThrow(300L)).thenReturn(openJob);
        when(applicationRepository.existsByJobIdAndCandidateId(300L, 101L)).thenReturn(false);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId(900L);
            return a;
        });
        when(historyRepository.save(any(ApplicationStatusHistory.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationDto dto = applicationService.apply(req);

        assertThat(dto.getId()).isEqualTo(900L);
        assertThat(dto.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(dto.getResumeId()).isEqualTo(500L);
        verify(eventPublisher, times(2)).publishEvent(any(NotificationEvent.class));
    }

    @Test
    void apply_duplicateApplication_throwsConflict() {
        ApplyJobRequest req = new ApplyJobRequest();
        req.setJobId(300L);

        when(candidateService.getCurrentCandidate()).thenReturn(candidate);
        when(jobService.findJobOrThrow(300L)).thenReturn(openJob);
        when(applicationRepository.existsByJobIdAndCandidateId(300L, 101L)).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(req))
                .isInstanceOf(DuplicateResourceException.class);
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void apply_closedJob_throwsBadRequest() {
        openJob.setStatus(JobStatus.CLOSED);
        ApplyJobRequest req = new ApplyJobRequest();
        req.setJobId(300L);

        when(candidateService.getCurrentCandidate()).thenReturn(candidate);
        when(jobService.findJobOrThrow(300L)).thenReturn(openJob);

        assertThatThrownBy(() -> applicationService.apply(req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateStatus_validTransition_recordsHistory() {
        Application app = Application.builder()
                .id(901L).job(openJob).candidate(candidate).status(ApplicationStatus.APPLIED).build();
        when(applicationRepository.findWithDetailsById(901L)).thenReturn(Optional.of(app));
        doNothing().when(companyService).assertCompanyManagementAccess(5L);
        when(applicationRepository.save(any())).thenReturn(app);
        when(userRepository.findById(22L)).thenReturn(Optional.of(recruiterUser));
        when(historyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(historyRepository.findByApplicationIdOrderByChangedAtAscIdAsc(901L)).thenReturn(List.of());

        UserPrincipal principal = new UserPrincipal(recruiterUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        UpdateApplicationStatusRequest req = new UpdateApplicationStatusRequest();
        req.setStatus(ApplicationStatus.SHORTLISTED);
        req.setRemarks("Strong Java background");

        ApplicationDto updated = applicationService.updateStatus(901L, req);

        assertThat(updated.getStatus()).isEqualTo(ApplicationStatus.SHORTLISTED);
        verify(historyRepository).save(any(ApplicationStatusHistory.class));
        verify(eventPublisher).publishEvent(any(NotificationEvent.class));
    }

    @Test
    void validator_rejectsInvalidTransitions() {
        assertThatThrownBy(() -> validator.validateRecruiterTransition(ApplicationStatus.APPLIED, ApplicationStatus.SELECTED))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> validator.validateRecruiterTransition(ApplicationStatus.REJECTED, ApplicationStatus.SHORTLISTED))
                .isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(() -> validator.validateCandidateWithdrawal(ApplicationStatus.SELECTED))
                .isInstanceOf(InvalidStateTransitionException.class);
    }
}
