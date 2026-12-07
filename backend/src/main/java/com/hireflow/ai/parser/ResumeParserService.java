package com.hireflow.ai.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.ai.dto.ParsedResumeDto;
import com.hireflow.ai.provider.AiGenerationResult;
import com.hireflow.ai.provider.AiTextGeneratorProvider;
import com.hireflow.entity.Role;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.resume.entity.Resume;
import com.hireflow.resume.repository.ResumeRepository;
import com.hireflow.resume.storage.StorageService;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts structured resume sections for candidate review without overwriting stored profiles.
 */
@Service
@RequiredArgsConstructor
public class ResumeParserService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(?:\\+?\\d{1,3}[\\s\\-]?)?(?:\\(?\\d{3,5}\\)?[\\s\\-]?){2,3}\\d{3,4}");

    private static final List<String> KNOWN_SKILLS = List.of(
            "Java", "Spring Boot", "Spring Security", "Hibernate", "JPA", "PostgreSQL", "MySQL", "MongoDB",
            "Redis", "Kafka", "Docker", "Kubernetes", "AWS", "Azure", "GCP", "React", "TypeScript", "JavaScript",
            "Tailwind CSS", "Node.js", "Python", "FastAPI", "Django", "REST API", "GraphQL", "Microservices",
            "Git", "CI/CD", "JUnit", "Mockito", "System Design", "SQL", "HTML", "CSS", "Linux"
    );

    private final ResumeRepository resumeRepository;
    private final StorageService storageService;
    private final ResumeTextExtractor textExtractor;
    private final AiTextGeneratorProvider aiProvider;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public ParsedResumeDto parseStoredResume(Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() != Role.ADMIN
                && !resume.getCandidate().getUser().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("You can only parse your own resumes");
        }

        Resource resource = storageService.loadAsResource(resume.getStorageKey());
        try {
            byte[] bytes = resource.getInputStream().readAllBytes();
            String text = textExtractor.extractText(bytes, resume.getContentType(), resume.getOriginalFilename());
            return parseExtractedText(text);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read stored resume file");
        }
    }

    public ParsedResumeDto parseUploadedResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume file is required");
        }
        try {
            String text = textExtractor.extractText(
                    file.getBytes(),
                    file.getContentType(),
                    file.getOriginalFilename());
            return parseExtractedText(text);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded resume file");
        }
    }

    ParsedResumeDto parseExtractedText(String text) {
        ParsedResumeDto heuristic = parseWithHeuristics(text);

        if (aiProvider.isConfigured() && !text.isBlank()) {
            String systemPrompt = """
                    You are a resume extraction parser. Extract ONLY factual fields present in the resume.
                    Return valid JSON with keys: name (string), email (string), phone (string),
                    skills (array of strings), education (array of strings), experience (array of strings),
                    projects (array of strings), certifications (array of strings). Return JSON only.""";
            AiGenerationResult aiResult = aiProvider.generateText(systemPrompt, text);
            if (aiResult.isAiGenerated() && aiResult.getContent() != null) {
                ParsedResumeDto llmParsed = tryParseAiJson(aiResult.getContent(), heuristic);
                if (llmParsed != null) {
                    return llmParsed;
                }
            }
        }
        return heuristic;
    }

    private ParsedResumeDto parseWithHeuristics(String text) {
        List<String> lines = Arrays.stream(text.split("\\r?\\n"))
                .map(String::trim)
                .filter(l -> !l.isEmpty())
                .toList();

        String email = firstMatch(EMAIL_PATTERN, text);
        String phone = firstMatch(PHONE_PATTERN, text);
        String name = inferName(lines, email);

        Set<String> detectedSkills = new LinkedHashSet<>();
        String lowerText = text.toLowerCase(Locale.ROOT);
        for (String skill : KNOWN_SKILLS) {
            String pattern = "(?<![a-z0-9])" + Pattern.quote(skill.toLowerCase(Locale.ROOT)) + "(?![a-z0-9])";
            if (Pattern.compile(pattern).matcher(lowerText).find()) {
                detectedSkills.add(skill);
            }
        }

        List<String> education = extractSectionLines(lines, Set.of("education", "academic", "qualification"));
        List<String> experience = extractSectionLines(lines, Set.of("experience", "employment", "work history"));
        List<String> projects = extractSectionLines(lines, Set.of("projects", "personal projects", "key projects"));
        List<String> certifications = extractSectionLines(lines, Set.of("certifications", "certificates", "licenses"));

        return ParsedResumeDto.builder()
                .name(name)
                .email(email)
                .phone(phone)
                .skills(new ArrayList<>(detectedSkills))
                .education(education)
                .experience(experience)
                .projects(projects)
                .certifications(certifications)
                .reviewRequired(true)
                .aiGenerated(false)
                .provider("RULE_BASED_FALLBACK")
                .note("Extracted via deterministic parser. Review before updating your profile.")
                .build();
    }

    private ParsedResumeDto tryParseAiJson(String raw, ParsedResumeDto fallback) {
        try {
            String cleaned = raw.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
            }
            JsonNode node = objectMapper.readTree(cleaned);
            return ParsedResumeDto.builder()
                    .name(nonBlankOrDefault(node.path("name").asText(null), fallback.getName()))
                    .email(nonBlankOrDefault(node.path("email").asText(null), fallback.getEmail()))
                    .phone(nonBlankOrDefault(node.path("phone").asText(null), fallback.getPhone()))
                    .skills(toStringList(node.path("skills"), fallback.getSkills()))
                    .education(toStringList(node.path("education"), fallback.getEducation()))
                    .experience(toStringList(node.path("experience"), fallback.getExperience()))
                    .projects(toStringList(node.path("projects"), fallback.getProjects()))
                    .certifications(toStringList(node.path("certifications"), fallback.getCertifications()))
                    .reviewRequired(true)
                    .aiGenerated(true)
                    .provider("GEMINI")
                    .note("Extracted via Gemini AI. Review before updating your profile.")
                    .build();
        } catch (Exception ex) {
            return null;
        }
    }

    private String inferName(List<String> lines, String email) {
        for (String line : lines) {
            if (email != null && line.contains(email)) {
                continue;
            }
            if (line.length() >= 3 && line.length() <= 60 && !line.contains("@") && !line.matches(".*\\d{4,}.*")) {
                return line;
            }
        }
        return null;
    }

    private List<String> extractSectionLines(List<String> lines, Set<String> headers) {
        List<String> captured = new ArrayList<>();
        boolean inSection = false;
        Set<String> allHeaders = Set.of(
                "summary", "objective", "skills", "technical skills", "education", "academic",
                "experience", "employment", "work history", "projects", "personal projects",
                "key projects", "certifications", "certificates", "licenses", "achievements");

        for (String line : lines) {
            String normalized = line.toLowerCase(Locale.ROOT).replaceAll("[:\\-]+$", "").trim();
            if (headers.contains(normalized)) {
                inSection = true;
                continue;
            }
            if (inSection && allHeaders.contains(normalized)) {
                break;
            }
            if (inSection && captured.size() < 10) {
                captured.add(line);
            }
        }
        return captured;
    }

    private String firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group().trim() : null;
    }

    private String nonBlankOrDefault(String candidate, String fallback) {
        return candidate != null && !candidate.isBlank() ? candidate.trim() : fallback;
    }

    private List<String> toStringList(JsonNode arrayNode, List<String> fallback) {
        if (!arrayNode.isArray() || arrayNode.isEmpty()) {
            return fallback;
        }
        List<String> list = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            String val = item.asText("").trim();
            if (!val.isEmpty()) {
                list.add(val);
            }
        }
        return list.isEmpty() ? fallback : list;
    }
}
