package com.hireflow.ai.matching;

import com.hireflow.ai.dto.ResumeMatchRequest;
import com.hireflow.ai.dto.ResumeMatchResultDto;
import com.hireflow.ai.parser.ResumeParserService;
import com.hireflow.ai.provider.AiGenerationResult;
import com.hireflow.ai.provider.AiTextGeneratorProvider;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.entity.CandidateSkill;
import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.candidate.repository.CandidateSkillRepository;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.entity.Role;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import com.hireflow.job.repository.JobSkillRepository;
import com.hireflow.job.service.JobService;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Transparent resume-job matcher using normalized skill overlap and experience alignment,
 * with optional LLM explanation enrichment when configured.
 */
@Service
@RequiredArgsConstructor
public class ResumeJobMatchingService {

    private static final String ADVISORY_DISCLAIMER =
            "Advisory score only based on skills and experience alignment; not a hiring decision or selection guarantee.";

    private final JobService jobService;
    private final JobSkillRepository jobSkillRepository;
    private final CandidateService candidateService;
    private final CandidateRepository candidateRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final ResumeParserService resumeParserService;
    private final AiTextGeneratorProvider aiProvider;

    @Transactional(readOnly = true)
    public ResumeMatchResultDto evaluateMatch(ResumeMatchRequest request) {
        Job job = jobService.findJobOrThrow(request.getJobId());
        Candidate candidate = resolveAuthorizedCandidate(request.getCandidateId());
        List<JobSkill> jobSkills = jobSkillRepository.findByJobId(job.getId());

        Map<String, String> candidateSkills = collectCandidateSkills(candidate.getId(), request.getResumeId());
        return scoreCandidateAgainstJob(job, jobSkills, candidate, candidateSkills, true);
    }

    public ResumeMatchResultDto scoreCandidateAgainstJob(
            Job job,
            List<JobSkill> jobSkills,
            Candidate candidate,
            Map<String, String> candidateSkillsNormalizedToDisplay,
            boolean allowAiNarrative) {

        List<String> matchingSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        double totalWeight = 0.0;
        double matchedWeight = 0.0;

        for (JobSkill js : jobSkills) {
            String normalized = js.getSkill().getNormalizedName();
            String display = js.getSkill().getName();
            double weight = js.isRequired() ? 2.0 : 1.0;
            totalWeight += weight;
            if (candidateSkillsNormalizedToDisplay.containsKey(normalized)) {
                matchingSkills.add(display);
                matchedWeight += weight;
            } else {
                missingSkills.add(display);
            }
        }

        double skillScore = totalWeight == 0.0 ? 75.0 : (matchedWeight / totalWeight) * 100.0;

        int candExp = candidate.getTotalExperienceYears() != null ? candidate.getTotalExperienceYears() : 0;
        int reqExp = job.getMinExperienceYears() != null ? job.getMinExperienceYears() : 0;
        double expScore;
        if (reqExp == 0 || candExp >= reqExp) {
            expScore = 100.0;
        } else {
            expScore = Math.max(0.0, (candExp / (double) reqExp) * 100.0);
        }

        double overall = Math.round((skillScore * 0.75 + expScore * 0.25) * 10.0) / 10.0;

        List<String> suggestions = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            suggestions.add("Highlight projects or coursework demonstrating: "
                    + String.join(", ", missingSkills.stream().limit(5).toList()));
        }
        if (candExp < reqExp) {
            suggestions.add("Job targets " + reqExp + "+ years of experience (profile shows " + candExp + " years); "
                    + "emphasize relevant production impact and internships.");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("Strong skill and experience overlap; tailor your cover letter to key job responsibilities.");
        }

        String explanation = String.format(
                "Matched %d of %d tracked job skills (%.0f%% skill alignment) and %d vs %d required years of experience.",
                matchingSkills.size(), jobSkills.size(), skillScore, candExp, reqExp);

        boolean aiGenerated = false;
        String provider = "RULE_BASED_FALLBACK";
        if (allowAiNarrative && aiProvider.isConfigured()) {
            String prompt = String.format(
                    "Job: %s (%d+ yrs exp). Matched skills: %s. Missing skills: %s. Candidate exp: %d yrs. "
                            + "Write a concise 2-sentence objective fit summary without protected attributes.",
                    job.getTitle(), reqExp, matchingSkills, missingSkills, candExp);
            AiGenerationResult res = aiProvider.generateText(
                    "Provide neutral, evidence-based recruitment fit commentary.", prompt);
            if (res.isAiGenerated() && res.getContent() != null) {
                explanation = res.getContent();
                aiGenerated = true;
                provider = res.getProvider();
            }
        }

        return ResumeMatchResultDto.builder()
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .candidateId(candidate.getId())
                .overallMatchScore(overall)
                .matchingSkills(matchingSkills)
                .missingSkills(missingSkills)
                .candidateExperienceYears(candExp)
                .requiredExperienceYears(reqExp)
                .matchExplanation(explanation)
                .improvementSuggestions(suggestions)
                .advisoryOnly(true)
                .disclaimer(ADVISORY_DISCLAIMER)
                .aiGenerated(aiGenerated)
                .provider(provider)
                .build();
    }

    public Map<String, String> collectCandidateSkills(Long candidateId, Long resumeId) {
        Map<String, String> skills = new LinkedHashMap<>();
        List<CandidateSkill> profileSkills = candidateSkillRepository.findByCandidateIdOrderByIdAsc(candidateId);
        for (CandidateSkill cs : profileSkills) {
            skills.put(cs.getSkill().getNormalizedName(), cs.getSkill().getName());
        }
        if (resumeId != null) {
            try {
                var parsed = resumeParserService.parseStoredResume(resumeId);
                if (parsed.getSkills() != null) {
                    for (String s : parsed.getSkills()) {
                        if (s != null && !s.isBlank()) {
                            skills.putIfAbsent(s.trim().toLowerCase(Locale.ROOT), s.trim());
                        }
                    }
                }
            } catch (Exception ignored) {
                // Keep profile skills if resume cannot be parsed
            }
        }
        return skills;
    }

    private Candidate resolveAuthorizedCandidate(Long requestedCandidateId) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.CANDIDATE) {
            Candidate own = candidateService.getCurrentCandidate();
            if (requestedCandidateId != null && !own.getId().equals(requestedCandidateId)) {
                throw new ForbiddenException("Candidates can only evaluate match scores for their own profile");
            }
            return own;
        }
        if (requestedCandidateId == null) {
            throw new ResourceNotFoundException("candidateId is required for recruiter/admin match evaluation");
        }
        return candidateRepository.findById(requestedCandidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + requestedCandidateId));
    }
}
