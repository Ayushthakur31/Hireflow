package com.hireflow.ai.matching;

import com.hireflow.ai.dto.CandidateRankingDto;
import com.hireflow.ai.dto.ResumeMatchResultDto;
import com.hireflow.application.entity.Application;
import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.candidate.entity.CandidateSkill;
import com.hireflow.candidate.repository.CandidateSkillRepository;
import com.hireflow.company.service.CompanyService;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import com.hireflow.job.repository.JobSkillRepository;
import com.hireflow.job.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Explainable applicant ranking strictly using skills and experience alignment (never protected attributes
 * and never auto-rejecting candidates).
 */
@Service
@RequiredArgsConstructor
public class CandidateRankingService {

    private final JobService jobService;
    private final CompanyService companyService;
    private final JobSkillRepository jobSkillRepository;
    private final ApplicationRepository applicationRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final ResumeJobMatchingService matchingService;

    @Transactional(readOnly = true)
    public CandidateRankingDto rankApplicantsForJob(Long jobId) {
        Job job = jobService.findJobOrThrow(jobId);
        companyService.assertCompanyManagementAccess(job.getCompany().getId());

        List<JobSkill> jobSkills = jobSkillRepository.findByJobId(jobId);
        List<Application> applications = applicationRepository.findByJobIdOrderByAppliedAtAsc(jobId);

        List<CandidateRankingDto.RankedApplicant> scored = new ArrayList<>();
        for (Application app : applications) {
            Map<String, String> candidateSkills = new LinkedHashMap<>();
            for (CandidateSkill cs : candidateSkillRepository.findByCandidateIdOrderByIdAsc(app.getCandidate().getId())) {
                candidateSkills.put(cs.getSkill().getNormalizedName(), cs.getSkill().getName());
            }

            ResumeMatchResultDto match = matchingService.scoreCandidateAgainstJob(
                    job, jobSkills, app.getCandidate(), candidateSkills, false);

            scored.add(CandidateRankingDto.RankedApplicant.builder()
                    .applicationId(app.getId())
                    .candidateId(app.getCandidate().getId())
                    .candidateName(app.getCandidate().getUser().getFullName())
                    .headline(app.getCandidate().getHeadline())
                    .matchScore(match.getOverallMatchScore())
                    .matchingSkills(match.getMatchingSkills())
                    .missingSkills(match.getMissingSkills())
                    .relevantExperienceYears(app.getCandidate().getTotalExperienceYears())
                    .applicationStatus(app.getStatus())
                    .explanation(match.getMatchExplanation())
                    .build());
        }

        scored.sort(Comparator
                .comparingDouble(CandidateRankingDto.RankedApplicant::getMatchScore)
                .reversed()
                .thenComparing(
                        CandidateRankingDto.RankedApplicant::getRelevantExperienceYears,
                        Comparator.nullsLast(Comparator.reverseOrder())));

        for (int i = 0; i < scored.size(); i++) {
            scored.get(i).setRank(i + 1);
        }

        return CandidateRankingDto.builder()
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .advisoryOnly(true)
                .protectedAttributesExcluded(true)
                .disclaimer("Advisory ranking based solely on job skill overlap and experience. Human review required.")
                .aiGenerated(false)
                .provider("RULE_BASED_FALLBACK")
                .rankedCandidates(scored)
                .build();
    }
}
