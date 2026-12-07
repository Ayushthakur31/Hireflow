package com.hireflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void registerLoginRefreshAndLogout_fullLifecycle() throws Exception {
        String email = "authflow-" + System.nanoTime() + "@hireflow.dev";
        Map<String, Object> registerPayload = Map.of(
                "fullName", "Neha Kulkarni",
                "email", email,
                "password", "SecurePass@2026",
                "role", "CANDIDATE",
                "location", "Pune");

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("CANDIDATE"))
                .andReturn();

        // Duplicate registration returns 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));

        // Invalid login returns 401 Unauthorized
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "WrongPass@1"))))
                .andExpect(status().isUnauthorized());

        // Valid login
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "SecurePass@2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode loginData = objectMapper.readTree(loginResult.getResponse().getContentAsString()).path("data");
        String accessToken = loginData.path("accessToken").asText();
        String refreshToken = loginData.path("refreshToken").asText();

        // Authenticated /me works
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email));

        // Refresh rotation succeeds
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        String newRefreshToken = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();
        assertThat(newRefreshToken).isNotEqualTo(refreshToken);

        // Old refresh token is revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
                .andExpect(status().isUnauthorized());

        // Logout revokes new refresh token
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", newRefreshToken))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", newRefreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedAndRoleBasedAuthorizationChecks() throws Exception {
        // Unauthenticated requests to protected routes return 401
        mockMvc.perform(get("/api/v1/candidates/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/notifications/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/dashboard")).andExpect(status().isUnauthorized());

        // Public endpoints remain accessible
        mockMvc.perform(get("/api/v1/jobs")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/companies")).andExpect(status().isOk());

        // Candidate cannot register as ADMIN
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Admin Wannabe",
                                "email", "wannabe-" + System.nanoTime() + "@test.com",
                                "password", "SecurePass@2026",
                                "role", "ADMIN"))))
                .andExpect(status().isForbidden());

        // Candidate blocked from Admin & Recruiter routes (403)
        String candEmail = "sec-cand-" + System.nanoTime() + "@test.com";
        MvcResult candReg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Sec Cand",
                                "email", candEmail,
                                "password", "SecurePass@2026",
                                "role", "CANDIDATE"))))
                .andExpect(status().isCreated())
                .andReturn();
        String candToken = objectMapper.readTree(candReg.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + candToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/analytics/admin").header("Authorization", "Bearer " + candToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + candToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Seeded Admin can access /api/v1/admin/dashboard
        String adminEmail = "sec-admin-" + System.nanoTime() + "@test.com";
        userRepository.save(User.builder()
                .email(adminEmail)
                .fullName("Platform Admin")
                .passwordHash(passwordEncoder.encode("AdminPass@2026"))
                .role(Role.ADMIN)
                .accountStatus(AccountStatus.ACTIVE)
                .build());

        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", adminEmail,
                                "password", "AdminPass@2026"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.analytics.totalUsers").isNumber());
    }
}
