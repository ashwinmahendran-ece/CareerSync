package com.placement.tracker;

import com.fasterxml.jackson.databind.JsonNode;
import com.placement.tracker.entity.User;
import com.placement.tracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void studentRegisterLoginRefreshRotationAndLogout() throws Exception {
        String regBody = """
                {
                  "name": "Test Student",
                  "email": "auth.student1@example.com",
                  "password": "Password@123",
                  "rollNumber": "AUTH001",
                  "department": "CSE",
                  "batch": "2022-2026",
                  "semester": 7,
                  "cgpa": 8.2
                }
                """;

        MvcResult regRes = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String accessToken1 = regJson.path("data").path("accessToken").asText();
        String refreshToken1 = regJson.path("data").path("refreshToken").asText();

        // Login with valid credentials + localhost Origin header (CORS)
        mockMvc.perform(post("/auth/login")
                        .header("Origin", "http://127.0.0.1:5148")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"AUTH.STUDENT1@example.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.email").value("auth.student1@example.com"));

        // Login with wrong password -> 401
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"auth.student1@example.com\",\"password\":\"WrongPassword\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        // Refresh token rotation
        MvcResult refreshRes = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        String refreshToken2 = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();
        assertThat(refreshToken2).isNotEqualTo(refreshToken1);

        // Reusing old rotated refreshToken1 must fail (reuse detection)
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken1 + "\"}"))
                .andExpect(status().isBadRequest());

        // Logout with refreshToken2 and accessToken1 -> revokes refresh token and blocklists access token
        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer " + accessToken1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken2 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Blocklisted access token must be rejected with 401
        mockMvc.perform(get("/student/profile")
                        .header("Authorization", "Bearer " + accessToken1))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void xssScriptTagsAreSanitizedFromInputs() throws Exception {
        String token = registerStudentAndGetToken(
                "<script>alert(1)</script>Clean Student",
                "xss.student@example.com",
                "XSS001",
                "CSE",
                8.1);

        mockMvc.perform(get("/student/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Clean Student"));
    }

    @Test
    void adminRegistrationBlockedWithoutSecretWhenAdminExists() throws Exception {
        // Bootstrap or ensure at least one admin exists using secret
        registerAdminWithSecretAndGetToken("Admin One", "admin.guard1@example.com", "EMP-GUARD-1");

        // Attempt to register another admin without secret or admin auth -> 403
        String unauthorizedBody = """
                {
                  "name": "Rogue Admin",
                  "email": "rogue@example.com",
                  "password": "Password@123",
                  "employeeId": "EMP-ROGUE",
                  "designation": "TPO"
                }
                """;
        mockMvc.perform(post("/auth/register/admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unauthorizedBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsReturnFieldErrors() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.meta.fieldErrors.email").exists())
                .andExpect(jsonPath("$.meta.fieldErrors.password").exists());
    }

    @Test
    void passwordResetTokenIsHashedInDatabase() throws Exception {
        registerStudentAndGetToken("Reset User", "reset.user@example.com", "RST001", "ECE", 7.8);

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"reset.user@example.com\"}"))
                .andExpect(status().isOk());

        User user = userRepository.findByEmail("reset.user@example.com").orElseThrow();
        assertThat(user.getPasswordResetToken()).isNotBlank();
        // SHA-256 hex digest is 64 chars, never a raw UUID (36 chars)
        assertThat(user.getPasswordResetToken()).hasSize(64);
    }

    @Test
    void unauthenticatedProtectedEndpointReturns401() throws Exception {
        mockMvc.perform(get("/student/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }
}
