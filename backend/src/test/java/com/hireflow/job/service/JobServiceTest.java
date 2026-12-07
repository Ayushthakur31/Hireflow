package com.hireflow.job.service;

import com.hireflow.candidate.entity.Skill;
import com.hireflow.candidate.repository.SkillRepository;
import com.hireflow.company.entity.Company;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.company.service.CompanyService;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.entity.WorkMode;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.InvalidStateTransitionException;
import com.hireflow.job.dto.CreateJobRequest;
import com.hireflow.job.dto.JobDto;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import com.hireflow.job.mapper.JobMapper;
import com.hireflow.job.repository.JobRepository;
import com.hireflow.job.repository.JobSkillRepository;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.recruiter.service.RecruiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private JobRepository jobRepository;
    @Mock private JobSkillRepository jobSkillRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private RecruiterService recruiterService;
    @Mock private CompanyService companyService;

    private JobService jobService;
    private Company company;
    private Recruiter recruiter;

    @BeforeEach
    void setUp() {
        jobService = new JobService(
                jobRepository, jobSkillRepository, skillRepository,
                companyRepository, recruiterRepository, recruiterService,
                companyService, new JobMapper());

        company = Company.builder().id(10L).name("Acme Tech").slug("acme-tech").build();
        User recUser = User.builder()
                .id(20L)
                .email("hr@acme.com")
                .fullName("HR Lead")
                .passwordHash("hash")
                .role(Role.RECRUITER)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        recruiter = Recruiter.builder().id(30L).user(recUser).company(company).build();
    }

    @Test
    void createJob_savesJobAndNormalizedSkills() {
        CreateJobRequest req = new CreateJobRequest();
        req.setTitle("Senior Java Backend Engineer");
        req.setDescription("Build scalable Spring Boot microservices.");
        req.setRequiredSkills(List.of("Java", "Spring Boot"));
        req.setPreferredSkills(List.of("Kafka"));
        req.setMinExperienceYears(2);
        req.setMaxExperienceYears(5);
        req.setEmploymentType(EmploymentType.FULL_TIME);
        req.setWorkMode(WorkMode.HYBRID);
        req.setLocation("Bengaluru");
        req.setSalaryMin(BigDecimal.valueOf(1800000));
        req.setSalaryMax(BigDecimal.valueOf(2800000));
        req.setApplicationDeadline(LocalDate.now().plusDays(30));
        req.setPublishImmediately(false);

        when(recruiterService.getCurrentRecruiterWithCompany()).thenReturn(recruiter);
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(100L);
            return j;
        });
        when(skillRepository.findByNormalizedName(any())).thenAnswer(inv -> {
            String norm = inv.getArgument(0);
            return Optional.of(Skill.builder().id(1L).name(norm).normalizedName(norm).build());
        });
        when(jobSkillRepository.save(any(JobSkill.class))).thenAnswer(inv -> inv.getArgument(0));

        JobDto result = jobService.createJob(req);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getStatus()).isEqualTo(JobStatus.DRAFT);
        assertThat(result.getRequiredSkills()).hasSize(2);
        assertThat(result.getPreferredSkills()).hasSize(1);
    }

    @Test
    void createJob_invalidSalaryRange_throwsBadRequest() {
        CreateJobRequest req = new CreateJobRequest();
        req.setTitle("Engineer");
        req.setDescription("Desc");
        req.setEmploymentType(EmploymentType.FULL_TIME);
        req.setLocation("Remote");
        req.setSalaryMin(BigDecimal.valueOf(200));
        req.setSalaryMax(BigDecimal.valueOf(100));

        when(recruiterService.getCurrentRecruiterWithCompany()).thenReturn(recruiter);

        assertThatThrownBy(() -> jobService.createJob(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Maximum salary");
    }

    @Test
    void publishJob_archivedJob_throwsInvalidStateTransition() {
        Job archived = Job.builder().id(55L).company(company).recruiter(recruiter).status(JobStatus.ARCHIVED).build();
        when(jobRepository.findWithDetailsById(55L)).thenReturn(Optional.of(archived));
        doNothing().when(companyService).assertCompanyManagementAccess(10L);

        assertThatThrownBy(() -> jobService.publishJob(55L))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void closeJob_unauthorizedRecruiter_throwsForbidden() {
        Job job = Job.builder().id(56L).company(company).recruiter(recruiter).status(JobStatus.OPEN).build();
        when(jobRepository.findWithDetailsById(56L)).thenReturn(Optional.of(job));
        doThrow(new ForbiddenException("Denied")).when(companyService).assertCompanyManagementAccess(10L);

        assertThatThrownBy(() -> jobService.closeJob(56L))
                .isInstanceOf(ForbiddenException.class);
    }
}
