package com.hireflow.job.service;

import com.hireflow.candidate.entity.Skill;
import com.hireflow.candidate.repository.SkillRepository;
import com.hireflow.company.entity.Company;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.company.service.CompanyService;
import com.hireflow.dto.PagedResponse;
import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.WorkMode;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.InvalidStateTransitionException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.job.dto.CreateJobRequest;
import com.hireflow.job.dto.JobDto;
import com.hireflow.job.dto.UpdateJobRequest;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import com.hireflow.job.mapper.JobMapper;
import com.hireflow.job.repository.JobRepository;
import com.hireflow.job.repository.JobSkillRepository;
import com.hireflow.job.repository.JobSpecification;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.recruiter.service.RecruiterService;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;
    private final JobSkillRepository jobSkillRepository;
    private final SkillRepository skillRepository;
    private final CompanyRepository companyRepository;
    private final RecruiterRepository recruiterRepository;
    private final RecruiterService recruiterService;
    private final CompanyService companyService;
    private final JobMapper jobMapper;

    @Transactional
    public JobDto createJob(CreateJobRequest request) {
        Recruiter recruiter = recruiterService.getCurrentRecruiterWithCompany();
        Company company = recruiter.getCompany();

        validateRanges(
                request.getMinExperienceYears(),
                request.getMaxExperienceYears(),
                request.getSalaryMin(),
                request.getSalaryMax(),
                request.getApplicationDeadline());

        Job job = Job.builder()
                .company(company)
                .recruiter(recruiter)
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .responsibilities(trimToNull(request.getResponsibilities()))
                .qualifications(trimToNull(request.getQualifications()))
                .minExperienceYears(request.getMinExperienceYears() != null ? request.getMinExperienceYears() : 0)
                .maxExperienceYears(request.getMaxExperienceYears())
                .employmentType(request.getEmploymentType())
                .workMode(request.getWorkMode() != null ? request.getWorkMode() : WorkMode.ONSITE)
                .location(request.getLocation().trim())
                .salaryMin(request.getSalaryMin())
                .salaryMax(request.getSalaryMax())
                .salaryCurrency(request.getSalaryCurrency() != null && !request.getSalaryCurrency().isBlank()
                        ? request.getSalaryCurrency().trim().toUpperCase(Locale.ROOT)
                        : "USD")
                .openingsCount(request.getOpeningsCount() != null ? request.getOpeningsCount() : 1)
                .applicationDeadline(request.getApplicationDeadline())
                .status(request.isPublishImmediately() ? JobStatus.OPEN : JobStatus.DRAFT)
                .build();

        job = jobRepository.save(job);
        List<JobSkill> savedSkills = saveJobSkills(job, request.getRequiredSkills(), request.getPreferredSkills());
        return jobMapper.toDto(job, savedSkills);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobDto> listPublishedJobs(Pageable pageable) {
        Page<Job> page = jobRepository.findByStatus(JobStatus.OPEN, pageable);
        return toPagedDtos(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobDto> searchJobs(
            String keyword,
            List<String> skills,
            String location,
            EmploymentType employmentType,
            WorkMode workMode,
            Integer minExperience,
            Integer maxExperience,
            BigDecimal minSalary,
            BigDecimal maxSalary,
            Long companyId,
            Pageable pageable) {
        Page<Job> page = jobRepository.findAll(
                JobSpecification.filterJobs(
                        keyword,
                        skills,
                        location,
                        employmentType,
                        workMode,
                        minExperience,
                        maxExperience,
                        minSalary,
                        maxSalary,
                        companyId,
                        JobStatus.OPEN),
                pageable);
        return toPagedDtos(page);
    }

    @Transactional(readOnly = true)
    public JobDto getJobById(Long id) {
        Job job = findJobOrThrow(id);
        if (job.getStatus() != JobStatus.OPEN && !hasCompanyAccessOrAdmin(job.getCompany().getId())) {
            throw new ForbiddenException("This job posting is not publicly available");
        }
        List<JobSkill> skills = jobSkillRepository.findByJobId(job.getId());
        return jobMapper.toDto(job, skills);
    }

    @Transactional
    public JobDto updateJob(Long id, UpdateJobRequest request) {
        Job job = findJobOrThrow(id);
        companyService.assertCompanyManagementAccess(job.getCompany().getId());

        if (job.getStatus() == JobStatus.ARCHIVED) {
            throw new InvalidStateTransitionException("Archived jobs cannot be edited");
        }

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            job.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            job.setDescription(request.getDescription().trim());
        }
        if (request.getResponsibilities() != null) {
            job.setResponsibilities(trimToNull(request.getResponsibilities()));
        }
        if (request.getQualifications() != null) {
            job.setQualifications(trimToNull(request.getQualifications()));
        }
        if (request.getMinExperienceYears() != null) {
            job.setMinExperienceYears(request.getMinExperienceYears());
        }
        if (request.getMaxExperienceYears() != null) {
            job.setMaxExperienceYears(request.getMaxExperienceYears());
        }
        if (request.getEmploymentType() != null) {
            job.setEmploymentType(request.getEmploymentType());
        }
        if (request.getWorkMode() != null) {
            job.setWorkMode(request.getWorkMode());
        }
        if (request.getLocation() != null && !request.getLocation().isBlank()) {
            job.setLocation(request.getLocation().trim());
        }
        if (request.getSalaryMin() != null) {
            job.setSalaryMin(request.getSalaryMin());
        }
        if (request.getSalaryMax() != null) {
            job.setSalaryMax(request.getSalaryMax());
        }
        if (request.getSalaryCurrency() != null && !request.getSalaryCurrency().isBlank()) {
            job.setSalaryCurrency(request.getSalaryCurrency().trim().toUpperCase(Locale.ROOT));
        }
        if (request.getOpeningsCount() != null) {
            job.setOpeningsCount(request.getOpeningsCount());
        }
        if (request.getApplicationDeadline() != null) {
            job.setApplicationDeadline(request.getApplicationDeadline());
        }

        validateRanges(
                job.getMinExperienceYears(),
                job.getMaxExperienceYears(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getApplicationDeadline());

        job = jobRepository.save(job);

        List<JobSkill> skills;
        if (request.getRequiredSkills() != null || request.getPreferredSkills() != null) {
            List<JobSkill> existing = jobSkillRepository.findByJobId(job.getId());
            List<String> required = request.getRequiredSkills() != null
                    ? request.getRequiredSkills()
                    : existing.stream().filter(JobSkill::isRequired).map(js -> js.getSkill().getName()).toList();
            List<String> preferred = request.getPreferredSkills() != null
                    ? request.getPreferredSkills()
                    : existing.stream().filter(js -> !js.isRequired()).map(js -> js.getSkill().getName()).toList();
            jobSkillRepository.deleteByJobId(job.getId());
            jobSkillRepository.flush();
            skills = saveJobSkills(job, required, preferred);
        } else {
            skills = jobSkillRepository.findByJobId(job.getId());
        }

        return jobMapper.toDto(job, skills);
    }

    @Transactional
    public JobDto publishJob(Long id) {
        Job job = findJobOrThrow(id);
        companyService.assertCompanyManagementAccess(job.getCompany().getId());

        if (job.getStatus() == JobStatus.ARCHIVED) {
            throw new InvalidStateTransitionException("Archived jobs cannot be published");
        }
        job.setStatus(JobStatus.OPEN);
        job = jobRepository.save(job);
        return jobMapper.toDto(job, jobSkillRepository.findByJobId(job.getId()));
    }

    @Transactional
    public JobDto closeJob(Long id) {
        Job job = findJobOrThrow(id);
        companyService.assertCompanyManagementAccess(job.getCompany().getId());

        if (job.getStatus() == JobStatus.ARCHIVED) {
            throw new InvalidStateTransitionException("Job is already archived");
        }
        job.setStatus(JobStatus.CLOSED);
        job = jobRepository.save(job);
        return jobMapper.toDto(job, jobSkillRepository.findByJobId(job.getId()));
    }

    @Transactional
    public void archiveJob(Long id) {
        Job job = findJobOrThrow(id);
        companyService.assertCompanyManagementAccess(job.getCompany().getId());
        job.setStatus(JobStatus.ARCHIVED);
        jobRepository.save(job);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobDto> getMyJobs(Pageable pageable) {
        Recruiter recruiter = recruiterService.getCurrentRecruiter();
        Page<Job> page = jobRepository.findByRecruiterId(recruiter.getId(), pageable);
        return toPagedDtos(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobDto> getCompanyJobs(Long companyId, Pageable pageable) {
        if (!companyRepository.existsById(companyId)) {
            throw new ResourceNotFoundException("Company not found with id: " + companyId);
        }
        companyService.assertCompanyManagementAccess(companyId);
        Page<Job> page = jobRepository.findByCompanyId(companyId, pageable);
        return toPagedDtos(page);
    }

    public Job findJobOrThrow(Long id) {
        return jobRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + id));
    }

    public PagedResponse<JobDto> toPagedDtos(Page<Job> page) {
        List<Job> jobs = page.getContent();
        if (jobs.isEmpty()) {
            return PagedResponse.from(page.map(j -> jobMapper.toDto(j, List.of())));
        }
        List<Long> jobIds = jobs.stream().map(Job::getId).toList();
        Map<Long, List<JobSkill>> skillsByJobId = jobSkillRepository.findByJobIdIn(jobIds)
                .stream()
                .collect(Collectors.groupingBy(js -> js.getJob().getId()));

        Page<JobDto> dtoPage = page.map(job -> jobMapper.toDto(job, skillsByJobId.getOrDefault(job.getId(), List.of())));
        return PagedResponse.from(dtoPage);
    }

    private List<JobSkill> saveJobSkills(Job job, List<String> requiredSkills, List<String> preferredSkills) {
        // normalizedName -> isRequired (required wins if skill appears in both lists)
        Map<String, SkillSpec> skillSpecs = new LinkedHashMap<>();
        if (preferredSkills != null) {
            for (String raw : preferredSkills) {
                addSkillSpec(skillSpecs, raw, false);
            }
        }
        if (requiredSkills != null) {
            for (String raw : requiredSkills) {
                addSkillSpec(skillSpecs, raw, true);
            }
        }

        List<JobSkill> saved = new ArrayList<>();
        for (Map.Entry<String, SkillSpec> entry : skillSpecs.entrySet()) {
            String normalized = entry.getKey();
            SkillSpec spec = entry.getValue();
            Skill skill = skillRepository.findByNormalizedName(normalized)
                    .orElseGet(() -> skillRepository.save(Skill.builder()
                            .name(spec.displayName())
                            .normalizedName(normalized)
                            .build()));
            JobSkill jobSkill = JobSkill.builder()
                    .job(job)
                    .skill(skill)
                    .required(spec.required())
                    .build();
            saved.add(jobSkillRepository.save(jobSkill));
        }
        return saved;
    }

    private void addSkillSpec(Map<String, SkillSpec> map, String raw, boolean required) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String display = raw.trim();
        String normalized = display.toLowerCase(Locale.ROOT);
        SkillSpec existing = map.get(normalized);
        if (existing == null || (required && !existing.required())) {
            map.put(normalized, new SkillSpec(display, required));
        }
    }

    private record SkillSpec(String displayName, boolean required) {
    }

    private void validateRanges(
            Integer minExp,
            Integer maxExp,
            BigDecimal minSalary,
            BigDecimal maxSalary,
            LocalDate deadline) {
        if (minExp != null && maxExp != null && maxExp < minExp) {
            throw new BadRequestException("Maximum experience cannot be less than minimum experience");
        }
        if (minSalary != null && maxSalary != null && maxSalary.compareTo(minSalary) < 0) {
            throw new BadRequestException("Maximum salary cannot be less than minimum salary");
        }
        if (deadline != null && deadline.isBefore(LocalDate.now())) {
            throw new BadRequestException("Application deadline cannot be in the past");
        }
    }

    private boolean hasCompanyAccessOrAdmin(Long companyId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            return false;
        }
        if (principal.getRole() == Role.ADMIN) {
            return true;
        }
        if (principal.getRole() != Role.RECRUITER) {
            return false;
        }
        return recruiterRepository.findByUserId(principal.getId())
                .map(r -> r.getCompany() != null && r.getCompany().getId().equals(companyId))
                .orElse(false);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
