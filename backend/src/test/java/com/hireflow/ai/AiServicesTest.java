package com.hireflow.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.ai.config.AiProperties;
import com.hireflow.ai.dto.GenerateInterviewQuestionsRequest;
import com.hireflow.ai.dto.GenerateJobDescriptionRequest;
import com.hireflow.ai.dto.GeneratedInterviewQuestionsDto;
import com.hireflow.ai.dto.GeneratedJobDescriptionDto;
import com.hireflow.ai.dto.ParsedResumeDto;
import com.hireflow.ai.dto.ResumeMatchResultDto;
import com.hireflow.ai.generator.InterviewQuestionGeneratorService;
import com.hireflow.ai.generator.JobDescriptionGeneratorService;
import com.hireflow.ai.matching.ResumeJobMatchingService;
import com.hireflow.ai.parser.ResumeParserService;
import com.hireflow.ai.parser.ResumeTextExtractor;
import com.hireflow.ai.provider.GeminiAiProvider;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.entity.Skill;
import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.candidate.repository.CandidateSkillRepository;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.company.entity.Company;
import com.hireflow.company.service.CompanyService;
import com.hireflow.entity.EmploymentType;
import com.hireflow.exception.BadRequestException;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import com.hireflow.job.repository.JobSkillRepository;
import com.hireflow.job.service.JobService;
import com.hireflow.resume.repository.ResumeRepository;
import com.hireflow.resume.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiServicesTest {

    @Mock private ResumeRepository resumeRepository;
    @Mock private StorageService storageService;
    @Mock private JobService jobService;
    @Mock private JobSkillRepository jobSkillRepository;
    @Mock private CandidateService candidateService;
    @Mock private CandidateRepository candidateRepository;
    @Mock private CandidateSkillRepository candidateSkillRepository;
    @Mock private CompanyService companyService;

    private GeminiAiProvider unconfiguredProvider;
    private ResumeTextExtractor textExtractor;
    private ResumeParserService resumeParserService;
    private ResumeJobMatchingService matchingService;
    private JobDescriptionGeneratorService jdGeneratorService;
    private InterviewQuestionGeneratorService questionGeneratorService;

    @BeforeEach
    void setUp() {
        AiProperties props = new AiProperties();
        props.setEnabled(true);
        props.getGemini().setApiKey("");
        unconfiguredProvider = new GeminiAiProvider(props);
        textExtractor = new ResumeTextExtractor();
        ObjectMapper objectMapper = new ObjectMapper();

        resumeParserService = new ResumeParserService(
                resumeRepository, storageService, textExtractor, unconfiguredProvider, objectMapper);
        matchingService = new ResumeJobMatchingService(
                jobService, jobSkillRepository, candidateService, candidateRepository,
                candidateSkillRepository, resumeParserService, unconfiguredProvider);
        jdGeneratorService = new JobDescriptionGeneratorService(unconfiguredProvider, objectMapper);
        questionGeneratorService = new InterviewQuestionGeneratorService(
                jobService, companyService, jobSkillRepository, candidateSkillRepository,
                unconfiguredProvider, objectMapper);
    }

    @Test
    void resumeParser_validDocx_extractsContactsSkillsAndSectionsWithoutMutatingProfile() throws Exception {
        byte[] docx = createSampleDocx(
                "Aarav Sharma",
                "aarav.sharma@example.com | +91 9876543210",
                "Skills: Java, Spring Boot, PostgreSQL, Docker",
                "Education",
                "B.Tech Computer Science - NIT",
                "Experience",
                "Backend Intern at CloudScale");
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docx);

        ParsedResumeDto parsed = resumeParserService.parseUploadedResume(file);

        assertThat(parsed.getName()).isEqualTo("Aarav Sharma");
        assertThat(parsed.getEmail()).isEqualTo("aarav.sharma@example.com");
        assertThat(parsed.getSkills()).contains("Java", "Spring Boot", "PostgreSQL", "Docker");
        assertThat(parsed.getEducation()).anyMatch(e -> e.contains("B.Tech"));
        assertThat(parsed.getExperience()).anyMatch(e -> e.contains("CloudScale"));
        assertThat(parsed.isReviewRequired()).isTrue();
        assertThat(parsed.isAiGenerated()).isFalse();
        assertThat(parsed.getProvider()).isEqualTo("RULE_BASED_FALLBACK");
    }

    @Test
    void resumeExtractor_malformedPdf_throwsBadRequestGracefully() {
        byte[] corrupt = "not-a-valid-pdf".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> textExtractor.extractText(corrupt, "application/pdf", "broken.pdf"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void matchingService_calculatesTransparentScoreAndMissingSkills() {
        Job job = Job.builder().id(1L).title("Java Developer").minExperienceYears(3).build();
        Skill java = Skill.builder().id(1L).name("Java").normalizedName("java").build();
        Skill spring = Skill.builder().id(2L).name("Spring Boot").normalizedName("spring boot").build();
        Skill kafka = Skill.builder().id(3L).name("Kafka").normalizedName("kafka").build();
        List<JobSkill> jobSkills = List.of(
                JobSkill.builder().job(job).skill(java).required(true).build(),
                JobSkill.builder().job(job).skill(spring).required(true).build(),
                JobSkill.builder().job(job).skill(kafka).required(false).build());
        Candidate candidate = Candidate.builder().id(10L).totalExperienceYears(3).build();

        ResumeMatchResultDto result = matchingService.scoreCandidateAgainstJob(
                job, jobSkills, candidate, Map.of("java", "Java", "spring boot", "Spring Boot"), true);

        assertThat(result.getMatchingSkills()).containsExactly("Java", "Spring Boot");
        assertThat(result.getMissingSkills()).containsExactly("Kafka");
        assertThat(result.getOverallMatchScore()).isGreaterThan(80.0);
        assertThat(result.isAdvisoryOnly()).isTrue();
        assertThat(result.isAiGenerated()).isFalse();
        assertThat(result.getProvider()).isEqualTo("RULE_BASED_FALLBACK");
    }

    @Test
    void jdGenerator_withoutApiKey_returnsTemplateFallback() {
        GenerateJobDescriptionRequest req = new GenerateJobDescriptionRequest();
        req.setJobTitle("Backend Engineer");
        req.setRequiredSkills(List.of("Java", "PostgreSQL"));
        req.setMinExperienceYears(2);
        req.setLocation("Hyderabad");
        req.setEmploymentType(EmploymentType.FULL_TIME);

        GeneratedJobDescriptionDto dto = jdGeneratorService.generate(req);

        assertThat(dto.getOverview()).contains("Backend Engineer");
        assertThat(dto.getResponsibilities()).isNotEmpty();
        assertThat(dto.isEditableBeforePublish()).isTrue();
        assertThat(dto.isAiGenerated()).isFalse();
        assertThat(dto.getProvider()).isEqualTo("RULE_BASED_TEMPLATE");
    }

    @Test
    void questionGenerator_withoutApiKey_returnsStructuredTemplateQuestions() {
        Company company = Company.builder().id(5L).name("Acme").build();
        Job job = Job.builder().id(9L).title("Platform Engineer").company(company).minExperienceYears(2).build();
        Skill s = Skill.builder().id(1L).name("Kubernetes").normalizedName("kubernetes").build();
        when(jobService.findJobOrThrow(9L)).thenReturn(job);
        doNothing().when(companyService).assertCompanyManagementAccess(5L);
        when(jobSkillRepository.findByJobId(9L)).thenReturn(List.of(JobSkill.builder().job(job).skill(s).required(true).build()));

        GenerateInterviewQuestionsRequest req = new GenerateInterviewQuestionsRequest();
        req.setJobId(9L);

        GeneratedInterviewQuestionsDto dto = questionGeneratorService.generate(req);

        assertThat(dto.getTechnicalQuestions()).hasSize(3);
        assertThat(dto.getBehavioralQuestions()).hasSize(3);
        assertThat(dto.getProblemSolvingQuestions()).hasSize(3);
        assertThat(dto.getSituationalQuestions()).hasSize(3);
        assertThat(dto.isAiGenerated()).isFalse();
        assertThat(dto.getProvider()).isEqualTo("RULE_BASED_TEMPLATE");
    }

    private byte[] createSampleDocx(String... paragraphs) throws Exception {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        xml.append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>");
        for (String p : paragraphs) {
            xml.append("<w:p><w:r><w:t>").append(p).append("</w:t></w:r></w:p>");
        }
        xml.append("</w:body></w:document>");

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write(xml.toString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return baos.toByteArray();
    }
}
