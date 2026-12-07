package com.hireflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.repository.UserRepository;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecruitmentWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void endToEndRecruitmentLifecycle_companyIsolationNotificationsAnalyticsAndAi() throws Exception {
        long suffix = System.nanoTime();

        // 1. Create Admin user & login
        String adminEmail = "wf-admin-" + suffix + "@hireflow.dev";
        userRepository.save(User.builder()
                .email(adminEmail)
                .fullName("Workflow Admin")
                .passwordHash(passwordEncoder.encode("AdminPass@2026"))
                .role(Role.ADMIN)
                .accountStatus(AccountStatus.ACTIVE)
                .build());
        String adminToken = login(adminEmail, "AdminPass@2026");

        // 2. Register Recruiter A (with Company A) & Recruiter B (with Company B)
        String recAToken = register("Recruiter Alpha", "rec-a-" + suffix + "@alpha.dev",
                "RECRUITER", "AlphaSystems-" + suffix);
        String recBToken = register("Recruiter Beta", "rec-b-" + suffix + "@beta.dev",
                "RECRUITER", "BetaSystems-" + suffix);

        MvcResult companyARes = mockMvc.perform(get("/api/v1/companies/my")
                        .header("Authorization", "Bearer " + recAToken))
                .andExpect(status().isOk())
                .andReturn();
        long companyAId = objectMapper.readTree(companyARes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 3. Admin verifies Company A
        mockMvc.perform(patch("/api/v1/admin/companies/" + companyAId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("remarks", "Verified domain"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));

        // 4. Recruiter A posts a job; Recruiter B cannot modify it (403)
        Map<String, Object> jobPayload = Map.ofEntries(
                Map.entry("title", "SDE-1 Java Backend"),
                Map.entry("description", "Design and build Spring Boot APIs with PostgreSQL."),
                Map.entry("requiredSkills", List.of("Java", "Spring Boot", "PostgreSQL")),
                Map.entry("preferredSkills", List.of("Docker")),
                Map.entry("minExperienceYears", 1),
                Map.entry("maxExperienceYears", 4),
                Map.entry("employmentType", "FULL_TIME"),
                Map.entry("workMode", "HYBRID"),
                Map.entry("location", "Bengaluru"),
                Map.entry("applicationDeadline", LocalDate.now().plusDays(20).toString()),
                Map.entry("publishImmediately", true)
        );
        MvcResult jobRes = mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + recAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();
        long jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(patch("/api/v1/jobs/" + jobId + "/close")
                        .header("Authorization", "Bearer " + recBToken))
                .andExpect(status().isForbidden());

        // Public search finds the published job
        mockMvc.perform(get("/api/v1/jobs/search")
                        .param("keyword", "SDE-1")
                        .param("skills", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == " + jobId + ")]").exists());

        // 5. Register Candidate, update profile + skills, upload PDF resume
        String candToken = register("Siddharth Rao", "cand-" + suffix + "@mail.dev", "CANDIDATE", null);

        mockMvc.perform(put("/api/v1/candidates/me")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Siddharth Rao",
                                "location", "Bengaluru",
                                "headline", "Java & Spring Boot Developer",
                                "totalExperienceYears", 2))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/candidates/me/skills")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("skillName", "Java", "yearsOfExperience", 2))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/candidates/me/skills")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("skillName", "Spring Boot", "yearsOfExperience", 2))))
                .andExpect(status().isCreated());

        MockMultipartFile pdfResume = new MockMultipartFile(
                "file",
                "siddharth_resume.pdf",
                "application/pdf",
                "%PDF-1.4\nSiddharth Rao\nJava Spring Boot PostgreSQL".getBytes(StandardCharsets.UTF_8));
        MvcResult resumeRes = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(pdfResume)
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn();
        long resumeId = objectMapper.readTree(resumeRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Recruiter B cannot download Candidate's resume before application (403)
        mockMvc.perform(get("/api/v1/resumes/" + resumeId)
                        .header("Authorization", "Bearer " + recBToken))
                .andExpect(status().isForbidden());

        // 6. Candidate applies -> duplicate application blocked with 409
        MvcResult applyRes = mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "jobId", jobId,
                                "resumeId", resumeId,
                                "coverLetter", "Strong Java backend fit."))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("APPLIED"))
                .andReturn();
        long applicationId = objectMapper.readTree(applyRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("jobId", jobId))))
                .andExpect(status().isConflict());

        // Candidate cannot change own status via recruiter endpoint (403)
        mockMvc.perform(patch("/api/v1/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SHORTLISTED"))))
                .andExpect(status().isForbidden());

        // 7. Recruiter A downloads applicant resume, shortlists, schedules interview, submits feedback
        mockMvc.perform(get("/api/v1/resumes/" + resumeId)
                        .header("Authorization", "Bearer " + recAToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"siddharth_resume.pdf\""));

        mockMvc.perform(patch("/api/v1/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + recAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "SHORTLISTED",
                                "remarks", "Solid backend skills",
                                "internalNotes", "Confidential: Top 10% score"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHORTLISTED"));

        // Candidate view masks internalNotes
        mockMvc.perform(get("/api/v1/applications/" + applicationId)
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.internalNotes").doesNotExist())
                .andExpect(jsonPath("$.data.history.length()").value(2));

        // Recruiter A schedules interview -> auto-transitions application to INTERVIEW_SCHEDULED
        MvcResult interviewRes = mockMvc.perform(post("/api/v1/interviews")
                        .header("Authorization", "Bearer " + recAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "applicationId", applicationId,
                                "title", "Backend Deep Dive",
                                "interviewType", "TECHNICAL",
                                "scheduledAt", Instant.now().plus(2, ChronoUnit.DAYS).toString(),
                                "durationMinutes", 60,
                                "meetingLink", "https://meet.hireflow.dev/deep-dive",
                                "interviewerName", "Vikram Desai"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"))
                .andReturn();
        long interviewId = objectMapper.readTree(interviewRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/interviews/" + interviewId + "/feedback")
                        .header("Authorization", "Bearer " + recAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "technicalScore", 5,
                                "communicationScore", 4,
                                "problemSolvingScore", 5,
                                "overallRating", 5,
                                "recommendation", "STRONG_HIRE",
                                "comments", "Clean architecture thinking."))))
                .andExpect(status().isCreated());

        // Candidate views upcoming interviews
        mockMvc.perform(get("/api/v1/interviews/upcoming")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(interviewId));

        // 8. Async notifications arrive for Candidate and can be marked read
        Awaitility.await().atMost(5, TimeUnit.SECONDS).untilAsserted(() ->
                mockMvc.perform(get("/api/v1/notifications/me/unread-count")
                                .header("Authorization", "Bearer " + candToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.unreadCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
        );

        MvcResult notifList = mockMvc.perform(get("/api/v1/notifications/me")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andReturn();
        long firstNotifId = objectMapper.readTree(notifList.getResponse().getContentAsString())
                .path("data").path("content").get(0).path("id").asLong();

        // Recruiter cannot mark Candidate's notification read (403)
        mockMvc.perform(patch("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + recAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        // 9. Analytics endpoints reflect persisted DB state
        mockMvc.perform(get("/api/v1/analytics/candidate")
                        .header("Authorization", "Bearer " + candToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalApplications").value(1))
                .andExpect(jsonPath("$.data.interviewScheduledApplications").value(1));

        mockMvc.perform(get("/api/v1/analytics/recruiter")
                        .header("Authorization", "Bearer " + recAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalJobs").value(1))
                .andExpect(jsonPath("$.data.totalApplications").value(1));

        // 10. AI endpoints (capabilities, match, ranking, JD & interview question generation)
        mockMvc.perform(get("/api/v1/ai/capabilities")
                        .header("Authorization", "Bearer " + recAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.advisoryOnly").value(true));

        mockMvc.perform(post("/api/v1/ai/match")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("jobId", jobId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchingSkills").isArray())
                .andExpect(jsonPath("$.data.advisoryOnly").value(true));

        mockMvc.perform(get("/api/v1/ai/jobs/" + jobId + "/rank-candidates")
                        .header("Authorization", "Bearer " + recAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rankedCandidates[0].rank").value(1))
                .andExpect(jsonPath("$.data.protectedAttributesExcluded").value(true));

        // Recruiter B cannot rank candidates for Recruiter A's job (403)
        mockMvc.perform(get("/api/v1/ai/jobs/" + jobId + "/rank-candidates")
                        .header("Authorization", "Bearer " + recBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/ai/jobs/generate-description")
                        .header("Authorization", "Bearer " + recAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "jobTitle", "Java Backend Engineer",
                                "requiredSkills", List.of("Java", "Spring Boot"),
                                "minExperienceYears", 2,
                                "employmentType", "FULL_TIME"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.aiGenerated").value(false))
                .andExpect(jsonPath("$.data.provider").value("RULE_BASED_TEMPLATE"));

        mockMvc.perform(post("/api/v1/ai/interviews/generate-questions")
                        .header("Authorization", "Bearer " + recAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("jobId", jobId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.technicalQuestions").isNotEmpty());
    }

    private String register(String name, String email, String role, String companyName) throws Exception {
        Map<String, Object> body = companyName != null
                ? Map.of("fullName", name, "email", email, "password", "SecurePass@2026",
                        "role", role, "companyName", companyName)
                : Map.of("fullName", name, "email", email, "password", "SecurePass@2026", "role", role);

        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.path("data").path("accessToken").asText();
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
