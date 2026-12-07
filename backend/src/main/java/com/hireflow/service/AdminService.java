package com.hireflow.service;

import com.hireflow.analytics.service.AnalyticsService;
import com.hireflow.application.dto.ApplicationDto;
import com.hireflow.application.entity.Application;
import com.hireflow.application.mapper.ApplicationMapper;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.company.dto.CompanyDto;
import com.hireflow.company.entity.Company;
import com.hireflow.company.mapper.CompanyMapper;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.dto.AdminActionRequest;
import com.hireflow.dto.AdminAuditLogDto;
import com.hireflow.dto.AdminDashboardDto;
import com.hireflow.dto.PagedResponse;
import com.hireflow.dto.UserSummaryDto;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.AdminAuditLog;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.NotificationType;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.job.dto.JobDto;
import com.hireflow.job.entity.Job;
import com.hireflow.job.repository.JobRepository;
import com.hireflow.job.service.JobService;
import com.hireflow.mapper.UserMapper;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.repository.AdminAuditLogRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.RefreshTokenRepository;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final RecruiterRepository recruiterRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AdminAuditLogRepository auditLogRepository;
    private final UserMapper userMapper;
    private final CompanyMapper companyMapper;
    private final ApplicationMapper applicationMapper;
    private final JobService jobService;
    private final AnalyticsService analyticsService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PagedResponse<UserSummaryDto> listUsers(
            String keyword,
            Role role,
            AccountStatus accountStatus,
            Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (accountStatus != null) {
                predicates.add(cb.equal(root.get("accountStatus"), accountStatus));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PagedResponse.from(userRepository.findAll(spec, pageable).map(userMapper::toSummaryDto));
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return userMapper.toSummaryDto(user);
    }

    @Transactional
    public UserSummaryDto activateUser(Long id, AdminActionRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user = userRepository.save(user);
        recordAudit("USER_ACTIVATED", "USER", id, request != null ? request.getRemarks() : null);
        return userMapper.toSummaryDto(user);
    }

    @Transactional
    public UserSummaryDto deactivateUser(Long id, AdminActionRequest request) {
        UserPrincipal currentAdmin = SecurityUtils.getCurrentUser();
        if (currentAdmin.getId().equals(id)) {
            throw new BadRequestException("Administrators cannot deactivate their own account");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setAccountStatus(AccountStatus.SUSPENDED);
        user = userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUser(user);
        recordAudit("USER_DEACTIVATED", "USER", id, request != null ? request.getRemarks() : null);
        return userMapper.toSummaryDto(user);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CompanyDto> listCompanies(
            String keyword,
            CompanyVerificationStatus status,
            Pageable pageable) {
        String trimmedKeyword = keyword != null && !keyword.isBlank() ? keyword.trim() : null;
        Page<Company> page;
        if (status != null && trimmedKeyword != null) {
            page = companyRepository.findByVerificationStatusAndNameContainingIgnoreCase(status, trimmedKeyword, pageable);
        } else if (status != null) {
            page = companyRepository.findByVerificationStatus(status, pageable);
        } else if (trimmedKeyword != null) {
            page = companyRepository.findByNameContainingIgnoreCase(trimmedKeyword, pageable);
        } else {
            page = companyRepository.findAll(pageable);
        }
        return PagedResponse.from(page.map(companyMapper::toDto));
    }

    @Transactional
    public CompanyDto verifyCompany(Long id, AdminActionRequest request) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + id));
        UserPrincipal currentAdmin = SecurityUtils.getCurrentUser();

        company.setVerificationStatus(CompanyVerificationStatus.VERIFIED);
        company.setVerifiedAt(Instant.now());
        company.setVerifiedByUserId(currentAdmin.getId());
        company = companyRepository.save(company);

        recordAudit("COMPANY_VERIFIED", "COMPANY", id, request != null ? request.getRemarks() : null);
        notifyCompanyRecruiters(company, true, request != null ? request.getRemarks() : null);

        return companyMapper.toDto(company);
    }

    @Transactional
    public CompanyDto rejectCompany(Long id, AdminActionRequest request) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + id));

        company.setVerificationStatus(CompanyVerificationStatus.REJECTED);
        company.setVerifiedAt(null);
        company.setVerifiedByUserId(null);
        company = companyRepository.save(company);

        recordAudit("COMPANY_REJECTED", "COMPANY", id, request != null ? request.getRemarks() : null);
        notifyCompanyRecruiters(company, false, request != null ? request.getRemarks() : null);

        return companyMapper.toDto(company);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobDto> listJobs(JobStatus status, Pageable pageable) {
        Page<Job> page = status != null
                ? jobRepository.findByStatus(status, pageable)
                : jobRepository.findAll(pageable);
        return jobService.toPagedDtos(page);
    }

    @Transactional
    public JobDto closeJob(Long id, AdminActionRequest request) {
        JobDto closed = jobService.closeJob(id);
        recordAudit("JOB_CLOSED", "JOB", id, request != null ? request.getRemarks() : null);
        return closed;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ApplicationDto> listApplications(ApplicationStatus status, Pageable pageable) {
        Page<Application> page = status != null
                ? applicationRepository.findByStatus(status, pageable)
                : applicationRepository.findAllBy(pageable);
        return PagedResponse.from(page.map(app -> applicationMapper.toDto(app, true, null)));
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboard() {
        List<AdminAuditLogDto> logs = auditLogRepository.findTop15ByOrderByCreatedAtDescIdDesc()
                .stream()
                .map(log -> AdminAuditLogDto.builder()
                        .id(log.getId())
                        .adminUserId(log.getAdminUserId())
                        .adminEmail(log.getAdminEmail())
                        .action(log.getAction())
                        .targetType(log.getTargetType())
                        .targetId(log.getTargetId())
                        .remarks(log.getRemarks())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();

        return AdminDashboardDto.builder()
                .analytics(analyticsService.getAdminAnalytics())
                .recentAuditLogs(logs)
                .build();
    }

    private void recordAudit(String action, String targetType, Long targetId, String remarks) {
        UserPrincipal admin = SecurityUtils.getCurrentUser();
        auditLogRepository.save(AdminAuditLog.builder()
                .adminUserId(admin.getId())
                .adminEmail(admin.getEmail())
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .remarks(remarks != null && !remarks.isBlank() ? remarks.trim() : null)
                .createdAt(Instant.now())
                .build());
    }

    private void notifyCompanyRecruiters(Company company, boolean verified, String remarks) {
        List<Recruiter> recruiters = recruiterRepository.findByCompanyIdOrderByIsPrimaryContactDescIdAsc(company.getId());
        String title = verified
                ? "Company verified: " + company.getName()
                : "Company verification rejected: " + company.getName();
        String baseMessage = verified
                ? company.getName() + " has been verified by HireFlow administrators."
                : company.getName() + " verification was rejected."
                        + (remarks != null && !remarks.isBlank() ? " Reason: " + remarks.trim() : "");

        for (Recruiter recruiter : recruiters) {
            User user = recruiter.getUser();
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientUserId(user.getId())
                    .recipientEmail(user.getEmail())
                    .recipientName(user.getFullName())
                    .type(NotificationType.COMPANY_VERIFIED)
                    .title(title)
                    .message(baseMessage)
                    .referenceType("COMPANY")
                    .referenceId(company.getId())
                    .sendEmail(true)
                    .build());
        }
    }
}
