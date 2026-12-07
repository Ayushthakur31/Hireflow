package com.hireflow.ai.generator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.ai.dto.GenerateInterviewQuestionsRequest;
import com.hireflow.ai.dto.GeneratedInterviewQuestionsDto;
import com.hireflow.ai.provider.AiGenerationResult;
import com.hireflow.ai.provider.AiTextGeneratorProvider;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InterviewQuestionGeneratorService {

    private final JobService jobService;
    private final CompanyService companyService;
    private final JobSkillRepository jobSkillRepository;
    private final CandidateSkillRepository candidateSkillRepository;
    private final AiTextGeneratorProvider aiProvider;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public GeneratedInterviewQuestionsDto generate(GenerateInterviewQuestionsRequest request) {
        Job job = jobService.findJobOrThrow(request.getJobId());
        companyService.assertCompanyManagementAccess(job.getCompany().getId());

        Set<String> contextSkills = new LinkedHashSet<>();
        for (JobSkill js : jobSkillRepository.findByJobId(job.getId())) {
            contextSkills.add(js.getSkill().getName());
        }
        if (request.getCandidateId() != null) {
            candidateSkillRepository.findByCandidateIdOrderByIdAsc(request.getCandidateId())
                    .forEach(cs -> contextSkills.add(cs.getSkill().getName()));
        }
        if (request.getFocusSkills() != null) {
            request.getFocusSkills().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .forEach(contextSkills::add);
        }

        List<String> skillList = new ArrayList<>(contextSkills);
        if (aiProvider.isConfigured()) {
            String systemPrompt = """
                    You are a senior technical interviewer. Generate structured, job-relevant interview questions.
                    Return valid JSON with keys: technicalQuestions, behavioralQuestions, problemSolvingQuestions,
                    situationalQuestions (each an array of 3 concise questions). Return JSON only.""";
            String userPrompt = String.format(
                    "Job Title: %s; Min Experience: %d years; Key Skills: %s",
                    job.getTitle(), job.getMinExperienceYears(), skillList);

            AiGenerationResult res = aiProvider.generateText(systemPrompt, userPrompt);
            if (res.isAiGenerated() && res.getContent() != null) {
                GeneratedInterviewQuestionsDto aiDto = parseAiResponse(res, job, request.getCandidateId());
                if (aiDto != null) {
                    return aiDto;
                }
            }
            return buildTemplateFallback(job, request.getCandidateId(), skillList, res.getFallbackReason());
        }

        return buildTemplateFallback(
                job,
                request.getCandidateId(),
                skillList,
                "GEMINI_API_KEY is not configured; generated via structured rule-based templates");
    }

    private GeneratedInterviewQuestionsDto parseAiResponse(
            AiGenerationResult res,
            Job job,
            Long candidateId) {
        try {
            String cleaned = res.getContent().trim()
                    .replaceAll("^```(?:json)?\\s*", "")
                    .replaceAll("\\s*```$", "");
            JsonNode node = objectMapper.readTree(cleaned);
            return GeneratedInterviewQuestionsDto.builder()
                    .jobId(job.getId())
                    .jobTitle(job.getTitle())
                    .candidateId(candidateId)
                    .technicalQuestions(readArray(node.path("technicalQuestions")))
                    .behavioralQuestions(readArray(node.path("behavioralQuestions")))
                    .problemSolvingQuestions(readArray(node.path("problemSolvingQuestions")))
                    .situationalQuestions(readArray(node.path("situationalQuestions")))
                    .aiGenerated(true)
                    .provider(res.getProvider())
                    .model(res.getModel())
                    .build();
        } catch (Exception ex) {
            return null;
        }
    }

    private GeneratedInterviewQuestionsDto buildTemplateFallback(
            Job job,
            Long candidateId,
            List<String> skills,
            String fallbackReason) {
        String primarySkill = skills.isEmpty() ? "core system architecture" : skills.get(0);
        String secondarySkill = skills.size() > 1 ? skills.get(1) : "data modeling and APIs";

        List<String> technical = List.of(
                "Explain how you have applied " + primarySkill + " in a production system and the trade-offs you made.",
                "How do you design reliable error handling, indexing, and transactions when working with " + secondarySkill + "?",
                "Walk through how you profile, debug, and resolve a latency bottleneck in a " + job.getTitle() + " workload.");

        List<String> behavioral = List.of(
                "Describe a time you disagreed with a technical approach on your team and how you resolved it.",
                "Tell me about a challenging deadline where you had to prioritize scope without compromising quality.",
                "Give an example of receiving critical feedback on your work and what you changed afterward.");

        List<String> problemSolving = List.of(
                "Design a rate-limited notification pipeline for " + job.getTitle() + " that prevents duplicate alerts under retries.",
                "How would you decompose a slow search query across skills and filters into an indexed, paginated endpoint?",
                "Suppose a downstream dependency begins timing out intermittently—how do you keep core flows resilient?");

        List<String> situational = List.of(
                "In your first 30 days as " + job.getTitle() + ", you inherit an undocumented module with failing tests. What is your plan?",
                "A production release introduces a subtle authorization regression. Walk through your triage and rollback steps.",
                "How would you handle conflicting requirements from two stakeholders with urgent timelines?");

        return GeneratedInterviewQuestionsDto.builder()
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .candidateId(candidateId)
                .technicalQuestions(technical)
                .behavioralQuestions(behavioral)
                .problemSolvingQuestions(problemSolving)
                .situationalQuestions(situational)
                .aiGenerated(false)
                .provider("RULE_BASED_TEMPLATE")
                .model("template-v1")
                .fallbackReason(fallbackReason)
                .build();
    }

    private List<String> readArray(JsonNode node) {
        if (!node.isArray()) {
            return List.of();
        }
        List<String> list = new ArrayList<>();
        for (JsonNode n : node) {
            String val = n.asText("").trim();
            if (!val.isEmpty()) {
                list.add(val);
            }
        }
        return list;
    }
}
