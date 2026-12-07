package com.hireflow.interview.service;

import com.hireflow.application.entity.Application;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.application.repository.ApplicationStatusHistoryRepository;
import com.hireflow.application.service.ApplicationService;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.entity.Company;
import com.hireflow.company.service.CompanyService;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.InterviewStatus;
import com.hireflow.entity.InterviewType;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.InvalidStateTransitionException;
import com.hireflow.interview.dto.CancelInterviewRequest;
import com.hireflow.interview.dto.InterviewDto;
import com.hireflow.interview.dto.ScheduleInterviewRequest;
import com.hireflow.interview.entity.Interview;
import com.hireflow.interview.mapper.InterviewMapper;
import com.hireflow.interview.repository.InterviewFeedbackRepository;
import com.hireflow.interview.repository.InterviewRepository;
import com.hireflow.job.entity.Job;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.recruiter.service.RecruiterService;
import com.hireflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock private InterviewRepository interviewRepository;
    @Mock private InterviewFeedbackRepository feedbackRepository;
    @Mock private ApplicationService applicationService;
    @Mock private ApplicationRepository applicationRepository;
    @Mock private ApplicationStatusHistoryRepository historyRepository;
    @Mock private CandidateService candidateService;
    @Mock private RecruiterService recruiterService;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private CompanyService companyService;
    @Mock private UserRepository userRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private InterviewService interviewService;
    private Recruiter recruiter;
    private Application application;

    @BeforeEach
    void setUp() {
        interviewService = new InterviewService(
                interviewRepository, feedbackRepository, applicationService,
                applicationRepository, historyRepository, candidateService,
                recruiterService, recruiterRepository, companyService,
                userRepository, new InterviewMapper(), eventPublisher);

        Company company = Company.builder().id(1L).name("HireFlow Corp").slug("hireflow").build();
        User recUser = User.builder().id(2L).email("rec@hf.com").fullName("Recruiter")
                .passwordHash("h").role(Role.RECRUITER).accountStatus(AccountStatus.ACTIVE).build();
        recruiter = Recruiter.builder().id(3L).user(recUser).company(company).build();

        User candUser = User.builder().id(4L).email("cand@hf.com").fullName("Candidate")
                .passwordHash("h").role(Role.CANDIDATE).accountStatus(AccountStatus.ACTIVE).build();
        Candidate candidate = Candidate.builder().id(5L).user(candUser).build();
        Job job = Job.builder().id(6L).title("Java SDE").company(company).recruiter(recruiter).build();
        application = Application.builder().id(7L).job(job).candidate(candidate).status(ApplicationStatus.SHORTLISTED).build();
    }

    @Test
    void scheduleInterview_transitionsApplicationAndPublishesEvent() {
        ScheduleInterviewRequest req = new ScheduleInterviewRequest();
        req.setApplicationId(7L);
        req.setTitle("Technical Round 1");
        req.setInterviewType(InterviewType.TECHNICAL);
        req.setScheduledAt(Instant.now().plus(2, ChronoUnit.DAYS));
        req.setMeetingLink("https://meet.hireflow.dev/round-1");
        req.setInterviewerName("Ananya");

        when(recruiterService.getCurrentRecruiterWithCompany()).thenReturn(recruiter);
        when(applicationService.findApplicationOrThrow(7L)).thenReturn(application);
        doNothing().when(companyService).assertCompanyManagementAccess(1L);
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> {
            Interview i = inv.getArgument(0);
            i.setId(70L);
            return i;
        });

        InterviewDto dto = interviewService.scheduleInterview(req);

        assertThat(dto.getId()).isEqualTo(70L);
        assertThat(dto.getStatus()).isEqualTo(InterviewStatus.SCHEDULED);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.INTERVIEW_SCHEDULED);
        verify(historyRepository).save(any());
        verify(eventPublisher).publishEvent(any(NotificationEvent.class));
    }

    @Test
    void scheduleOnlineInterview_missingMeetingLink_throwsBadRequest() {
        ScheduleInterviewRequest req = new ScheduleInterviewRequest();
        req.setApplicationId(7L);
        req.setTitle("Online Screen");
        req.setInterviewType(InterviewType.ONLINE);
        req.setScheduledAt(Instant.now().plus(1, ChronoUnit.DAYS));
        req.setInterviewerName("Ananya");

        when(recruiterService.getCurrentRecruiterWithCompany()).thenReturn(recruiter);
        when(applicationService.findApplicationOrThrow(7L)).thenReturn(application);
        doNothing().when(companyService).assertCompanyManagementAccess(1L);

        assertThatThrownBy(() -> interviewService.scheduleInterview(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Meeting link");
    }

    @Test
    void cancelInterview_completedInterview_throwsInvalidStateTransition() {
        Interview completed = Interview.builder()
                .id(71L).application(application).scheduledByRecruiter(recruiter)
                .status(InterviewStatus.COMPLETED).build();
        when(interviewRepository.findWithDetailsById(71L)).thenReturn(Optional.of(completed));
        doNothing().when(companyService).assertCompanyManagementAccess(1L);

        assertThatThrownBy(() -> interviewService.cancelInterview(71L, new CancelInterviewRequest()))
                .isInstanceOf(InvalidStateTransitionException.class);
    }
}
