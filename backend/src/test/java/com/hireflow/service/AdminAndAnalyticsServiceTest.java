package com.hireflow.service;

import com.hireflow.analytics.dto.CandidateAnalyticsDto;
import com.hireflow.analytics.service.AnalyticsService;
import com.hireflow.application.mapper.ApplicationMapper;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.dto.CompanyDto;
import com.hireflow.company.entity.Company;
import com.hireflow.company.mapper.CompanyMapper;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.dto.AdminActionRequest;
import com.hireflow.dto.UserSummaryDto;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.interview.repository.InterviewRepository;
import com.hireflow.job.repository.JobRepository;
import com.hireflow.job.service.JobService;
import com.hireflow.mapper.UserMapper;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.recruiter.service.RecruiterService;
import com.hireflow.repository.AdminAuditLogRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.RefreshTokenRepository;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAndAnalyticsServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private JobRepository jobRepository;
    @Mock private ApplicationRepository applicationRepository;
    @Mock private InterviewRepository interviewRepository;
    @Mock private CandidateService candidateService;
    @Mock private RecruiterService recruiterService;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private AdminAuditLogRepository auditLogRepository;
    @Mock private JobService jobService;
    @Mock private ApplicationEventPublisher eventPublisher;

    private AnalyticsService analyticsService;
    private AdminService adminService;
    private User adminUser;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(
                applicationRepository, interviewRepository, jobRepository,
                companyRepository, userRepository, candidateService, recruiterService);

        adminService = new AdminService(
                userRepository, companyRepository, jobRepository, applicationRepository,
                recruiterRepository, refreshTokenRepository, auditLogRepository,
                new UserMapper(), new CompanyMapper(), new ApplicationMapper(),
                jobService, analyticsService, eventPublisher);

        adminUser = User.builder()
                .id(1L).email("admin@hireflow.dev").fullName("System Admin")
                .passwordHash("h").role(Role.ADMIN).accountStatus(AccountStatus.ACTIVE).build();
        UserPrincipal principal = new UserPrincipal(adminUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deactivateSelf_throwsBadRequest() {
        assertThatThrownBy(() -> adminService.deactivateUser(1L, new AdminActionRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("own account");
    }

    @Test
    void deactivateOtherUser_suspendsRevokesTokensAndAudits() {
        User target = User.builder().id(2L).email("u@test.com").fullName("U")
                .passwordHash("h").role(Role.CANDIDATE).accountStatus(AccountStatus.ACTIVE).build();
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.save(any())).thenReturn(target);

        AdminActionRequest req = new AdminActionRequest();
        req.setRemarks("Policy violation");
        UserSummaryDto dto = adminService.deactivateUser(2L, req);

        assertThat(dto.getAccountStatus()).isEqualTo(AccountStatus.SUSPENDED);
        verify(refreshTokenRepository).revokeAllActiveByUser(target);
        verify(auditLogRepository).save(any());
    }

    @Test
    void verifyCompany_updatesStatusAuditsAndNotifiesRecruiters() {
        Company company = Company.builder().id(10L).name("Vertex Labs").slug("vertex-labs")
                .verificationStatus(CompanyVerificationStatus.PENDING).build();
        User recUser = User.builder().id(30L).email("hr@vertex.io").fullName("HR")
                .passwordHash("h").role(Role.RECRUITER).accountStatus(AccountStatus.ACTIVE).build();
        Recruiter rec = Recruiter.builder().id(31L).user(recUser).company(company).build();

        when(companyRepository.findById(10L)).thenReturn(Optional.of(company));
        when(companyRepository.save(any())).thenReturn(company);
        when(recruiterRepository.findByCompanyIdOrderByIsPrimaryContactDescIdAsc(10L)).thenReturn(List.of(rec));

        CompanyDto result = adminService.verifyCompany(10L, null);

        assertThat(result.getVerificationStatus()).isEqualTo(CompanyVerificationStatus.VERIFIED);
        assertThat(result.getVerifiedAt()).isNotNull();
        verify(auditLogRepository).save(any());
        verify(eventPublisher).publishEvent(any(NotificationEvent.class));
    }

    @Test
    void getCandidateAnalytics_aggregatesStatusCounts() {
        Candidate cand = Candidate.builder().id(50L).user(adminUser).build();
        when(candidateService.getCurrentCandidate()).thenReturn(cand);
        when(applicationRepository.countGroupedByStatusForCandidate(50L)).thenReturn(List.of(
                new Object[]{ApplicationStatus.APPLIED, 2L},
                new Object[]{ApplicationStatus.SHORTLISTED, 1L},
                new Object[]{ApplicationStatus.REJECTED, 1L}
        ));
        when(interviewRepository.countByApplicationCandidateIdAndStatusInAndScheduledAtAfter(eq(50L), any(), any()))
                .thenReturn(1L);
        when(applicationRepository.findAppliedAtSinceForCandidate(eq(50L), any())).thenReturn(List.of());

        CandidateAnalyticsDto dto = analyticsService.getCandidateAnalytics();

        assertThat(dto.getTotalApplications()).isEqualTo(4L);
        assertThat(dto.getShortlistedApplications()).isEqualTo(1L);
        assertThat(dto.getRejectedApplications()).isEqualTo(1L);
        assertThat(dto.getUpcomingInterviews()).isEqualTo(1L);
        assertThat(dto.getApplicationActivity()).hasSize(14);
    }
}
