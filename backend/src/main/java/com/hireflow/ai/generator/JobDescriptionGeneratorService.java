package com.hireflow.ai.generator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.ai.dto.GenerateJobDescriptionRequest;
import com.hireflow.ai.dto.GeneratedJobDescriptionDto;
import com.hireflow.ai.provider.AiGenerationResult;
import com.hireflow.ai.provider.AiTextGeneratorProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JobDescriptionGeneratorService {

    private final AiTextGeneratorProvider aiProvider;
    private final ObjectMapper objectMapper;

    public GeneratedJobDescriptionDto generate(GenerateJobDescriptionRequest request) {
        List<String> skills = request.getRequiredSkills() == null ? List.of()
                : request.getRequiredSkills().stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        int exp = request.getMinExperienceYears() != null ? request.getMinExperienceYears() : 0;
        String location = request.getLocation() != null && !request.getLocation().isBlank()
                ? request.getLocation().trim() : "Flexible / Hybrid";

        if (aiProvider.isConfigured()) {
            String systemPrompt = """
                    You are a technical recruitment writer. Generate an inclusive, bias-free job description.
                    Return valid JSON with keys: overview (string), responsibilities (string array),
                    requiredQualifications (string array), preferredQualifications (string array), skills (string array).
                    Return JSON only.""";
            String userPrompt = String.format(
                    "Title: %s; Skills: %s; Min Experience: %d years; Location: %s; Employment Type: %s",
                    request.getJobTitle(), skills, exp, location, request.getEmploymentType());

            AiGenerationResult res = aiProvider.generateText(systemPrompt, userPrompt);
            if (res.isAiGenerated() && res.getContent() != null) {
                GeneratedJobDescriptionDto aiDto = parseAiResponse(res, request.getJobTitle(), skills);
                if (aiDto != null) {
                    return aiDto;
                }
            }
            return buildTemplateFallback(request.getJobTitle(), skills, exp, location,
                    request.getEmploymentType().name(), res.getFallbackReason());
        }

        return buildTemplateFallback(request.getJobTitle(), skills, exp, location,
                request.getEmploymentType().name(),
                "GEMINI_API_KEY is not configured; generated via structured rule-based template");
    }

    private GeneratedJobDescriptionDto parseAiResponse(
            AiGenerationResult res,
            String jobTitle,
            List<String> fallbackSkills) {
        try {
            String cleaned = res.getContent().trim()
                    .replaceAll("^```(?:json)?\\s*", "")
                    .replaceAll("\\s*```$", "");
            JsonNode node = objectMapper.readTree(cleaned);
            return GeneratedJobDescriptionDto.builder()
                    .jobTitle(jobTitle)
                    .overview(node.path("overview").asText(""))
                    .responsibilities(readArray(node.path("responsibilities")))
                    .requiredQualifications(readArray(node.path("requiredQualifications")))
                    .preferredQualifications(readArray(node.path("preferredQualifications")))
                    .skills(readArray(node.path("skills")).isEmpty() ? fallbackSkills : readArray(node.path("skills")))
                    .editableBeforePublish(true)
                    .aiGenerated(true)
                    .provider(res.getProvider())
                    .model(res.getModel())
                    .build();
        } catch (Exception ex) {
            return null;
        }
    }

    private GeneratedJobDescriptionDto buildTemplateFallback(
            String jobTitle,
            List<String> skills,
            int exp,
            String location,
            String employmentType,
            String fallbackReason) {
        String skillText = skills.isEmpty() ? "modern software engineering practices" : String.join(", ", skills);

        String overview = String.format(
                "We are seeking a %s (%s) based in %s with %d+ years of relevant experience. "
                        + "In this role, you will design, build, and maintain scalable production systems utilizing %s.",
                jobTitle, employmentType.replace('_', ' ').toLowerCase(), location, exp, skillText);

        List<String> responsibilities = List.of(
                "Architect, implement, and test reliable features aligned with engineering standards.",
                "Collaborate across product, design, and backend teams to deliver maintainable solutions.",
                "Participate in code reviews, observability improvements, and continuous performance tuning.",
                "Document APIs, data models, and operational runbooks clearly.");

        List<String> requiredQuals = new ArrayList<>();
        requiredQuals.add(exp + "+ years of hands-on experience in a relevant engineering role.");
        if (!skills.isEmpty()) {
            requiredQuals.add("Demonstrated proficiency with " + skillText + ".");
        }
        requiredQuals.add("Strong foundation in data structures, testing, and clean system design.");

        List<String> preferredQuals = List.of(
                "Experience operating cloud-native services, CI/CD pipelines, and automated monitoring.",
                "Track record of mentoring peers and driving technical improvements.");

        return GeneratedJobDescriptionDto.builder()
                .jobTitle(jobTitle)
                .overview(overview)
                .responsibilities(responsibilities)
                .requiredQualifications(requiredQuals)
                .preferredQualifications(preferredQuals)
                .skills(skills)
                .editableBeforePublish(true)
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
        List<String> items = new ArrayList<>();
        for (JsonNode n : node) {
            String text = n.asText("").trim();
            if (!text.isEmpty()) {
                items.add(text);
            }
        }
        return items;
    }
}
