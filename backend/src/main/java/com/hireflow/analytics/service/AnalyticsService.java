package com.hireflow.analytics.service;

import com.hireflow.analytics.dto.AdminAnalyticsDto;
import com.hireflow.analytics.dto.CandidateAnalyticsDto;
import com.hireflow.analytics.dto.DailyCountDto;
import com.hireflow.analytics.dto.RecruiterAnalyticsDto;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.entity.ApplicationStatus;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.InterviewStatus;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.Role;
import com.hireflow.interview.repository.InterviewRepository;
import com.hireflow.job.repository.JobRepository;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.service.RecruiterService;
import com.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private static final int TREND_DAYS = 14;
    private static final Set<InterviewStatus> ACTIVE_INTERVIEW_STATUSES =
            EnumSet.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED);

    private final ApplicationRepository applicationRepository;
    private final InterviewRepository interviewRepository;
    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final CandidateService candidateService;
    private final RecruiterService recruiterService;

    @Transactional(readOnly = true)
    public CandidateAnalyticsDto getCandidateAnalytics() {
        Candidate candidate = candidateService.getCurrentCandidate();
        Long candidateId = candidate.getId();

        Map<String, Long> byStatus = toStatusMap(applicationRepository.countGroupedByStatusForCandidate(candidateId));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long upcoming = interviewRepository.countByApplicationCandidateIdAndStatusInAndScheduledAtAfter(
                candidateId, ACTIVE_INTERVIEW_STATUSES, Instant.now());

        Instant since = LocalDate.now(ZoneOffset.UTC).minusDays(TREND_DAYS - 1L).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<DailyCountDto> activity = bucketDailyCounts(
                applicationRepository.findAppliedAtSinceForCandidate(candidateId, since), TREND_DAYS);

        return CandidateAnalyticsDto.builder()
                .totalApplications(total)
                .underReviewApplications(byStatus.getOrDefault(ApplicationStatus.UNDER_REVIEW.name(), 0L))
                .shortlistedApplications(byStatus.getOrDefault(ApplicationStatus.SHORTLISTED.name(), 0L))
                .interviewScheduledApplications(byStatus.getOrDefault(ApplicationStatus.INTERVIEW_SCHEDULED.name(), 0L))
                .selectedApplications(byStatus.getOrDefault(ApplicationStatus.SELECTED.name(), 0L))
                .rejectedApplications(byStatus.getOrDefault(ApplicationStatus.REJECTED.name(), 0L))
                .upcomingInterviews(upcoming)
                .applicationsByStatus(byStatus)
                .applicationActivity(activity)
                .build();
    }

    @Transactional(readOnly = true)
    public RecruiterAnalyticsDto getRecruiterAnalytics() {
        Recruiter recruiter = recruiterService.getCurrentRecruiter();
        if (recruiter.getCompany() == null) {
            return RecruiterAnalyticsDto.builder()
                    .applicationsByStatus(emptyStatusMap())
                    .jobStats(List.of())
                    .build();
        }

        Long companyId = recruiter.getCompany().getId();
        Map<String, Long> byStatus = toStatusMap(applicationRepository.countGroupedByStatusForCompany(companyId));
        long totalApplications = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long shortlisted = byStatus.getOrDefault(ApplicationStatus.SHORTLISTED.name(), 0L);
        long interviewStage = byStatus.getOrDefault(ApplicationStatus.INTERVIEW_SCHEDULED.name(), 0L);
        long selected = byStatus.getOrDefault(ApplicationStatus.SELECTED.name(), 0L);

        long totalJobs = jobRepository.countByCompanyId(companyId);
        long activeJobs = jobRepository.countByCompanyIdAndStatus(companyId, JobStatus.OPEN);
        long closedJobs = jobRepository.countByCompanyIdAndStatus(companyId, JobStatus.CLOSED);
        long totalInterviews = interviewRepository.countByApplicationJobCompanyId(companyId);
        long upcomingInterviews = interviewRepository.countByApplicationJobCompanyIdAndStatusInAndScheduledAtAfter(
                companyId, ACTIVE_INTERVIEW_STATUSES, Instant.now());

        List<RecruiterAnalyticsDto.JobStatDto> jobStats = applicationRepository.getJobWiseStatsForCompany(companyId)
                .stream()
                .map(row -> RecruiterAnalyticsDto.JobStatDto.builder()
                        .jobId(((Number) row[0]).longValue())
                        .jobTitle((String) row[1])
                        .status((JobStatus) row[2])
                        .totalApplications(((Number) row[3]).longValue())
                        .shortlistedCount(((Number) row[4]).longValue())
                        .interviewCount(((Number) row[5]).longValue())
                        .selectedCount(((Number) row[6]).longValue())
                        .build())
                .toList();

        return RecruiterAnalyticsDto.builder()
                .companyId(companyId)
                .companyName(recruiter.getCompany().getName())
                .totalJobs(totalJobs)
                .activeJobs(activeJobs)
                .closedJobs(closedJobs)
                .totalApplications(totalApplications)
                .shortlistedCandidates(shortlisted)
                .interviewsScheduled(totalInterviews)
                .upcomingInterviews(upcomingInterviews)
                .selectedCandidates(selected)
                .shortlistRatePercent(percent(shortlisted + interviewStage + selected, totalApplications))
                .interviewRatePercent(percent(interviewStage + selected, totalApplications))
                .offerRatePercent(percent(selected, totalApplications))
                .applicationsByStatus(byStatus)
                .jobStats(jobStats)
                .build();
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsDto getAdminAnalytics() {
        long totalUsers = userRepository.count();
        long totalCandidates = userRepository.countByRole(Role.CANDIDATE);
        long totalRecruiters = userRepository.countByRole(Role.RECRUITER);
        long totalAdmins = userRepository.countByRole(Role.ADMIN);

        long totalCompanies = companyRepository.count();
        long verifiedCompanies = companyRepository.countByVerificationStatus(CompanyVerificationStatus.VERIFIED);
        long pendingCompanies = companyRepository.countByVerificationStatus(CompanyVerificationStatus.PENDING);
        long rejectedCompanies = companyRepository.countByVerificationStatus(CompanyVerificationStatus.REJECTED);

        long totalJobs = jobRepository.count();
        long activeJobs = jobRepository.countByStatus(JobStatus.OPEN);

        Map<String, Long> byStatus = toStatusMap(applicationRepository.countGroupedByStatus());
        long totalApplications = byStatus.values().stream().mapToLong(Long::longValue).sum();

        Instant since = LocalDate.now(ZoneOffset.UTC).minusDays(TREND_DAYS - 1L).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<DailyCountDto> userTrends = bucketDailyCounts(userRepository.findCreatedAtSince(since), TREND_DAYS);
        List<DailyCountDto> appTrends = bucketDailyCounts(applicationRepository.findAppliedAtSince(since), TREND_DAYS);

        return AdminAnalyticsDto.builder()
                .totalUsers(totalUsers)
                .totalCandidates(totalCandidates)
                .totalRecruiters(totalRecruiters)
                .totalAdmins(totalAdmins)
                .totalCompanies(totalCompanies)
                .verifiedCompanies(verifiedCompanies)
                .pendingCompanyVerifications(pendingCompanies)
                .rejectedCompanies(rejectedCompanies)
                .totalJobs(totalJobs)
                .activeJobs(activeJobs)
                .totalApplications(totalApplications)
                .applicationsByStatus(byStatus)
                .userRegistrationTrends(userTrends)
                .recruitmentActivityTrends(appTrends)
                .build();
    }

    private Map<String, Long> emptyStatusMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (ApplicationStatus status : ApplicationStatus.values()) {
            map.put(status.name(), 0L);
        }
        return map;
    }

    private Map<String, Long> toStatusMap(List<Object[]> rows) {
        Map<String, Long> map = emptyStatusMap();
        for (Object[] row : rows) {
            ApplicationStatus status = (ApplicationStatus) row[0];
            long count = ((Number) row[1]).longValue();
            map.put(status.name(), count);
        }
        return map;
    }

    private List<DailyCountDto> bucketDailyCounts(List<Instant> timestamps, int days) {
        LocalDate start = LocalDate.now(ZoneOffset.UTC).minusDays(days - 1L);
        Map<LocalDate, Long> buckets = new LinkedHashMap<>();
        for (int i = 0; i < days; i++) {
            buckets.put(start.plusDays(i), 0L);
        }
        for (Instant ts : timestamps) {
            LocalDate day = ts.atZone(ZoneOffset.UTC).toLocalDate();
            if (buckets.containsKey(day)) {
                buckets.computeIfPresent(day, (k, v) -> v + 1L);
            }
        }
        List<DailyCountDto> result = new ArrayList<>(days);
        buckets.forEach((date, count) -> result.add(new DailyCountDto(date.toString(), count)));
        return result;
    }

    private double percent(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return Math.round((numerator * 10000.0) / denominator) / 100.0;
    }
}
