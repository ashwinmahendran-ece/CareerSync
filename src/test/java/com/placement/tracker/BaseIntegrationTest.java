package com.placement.tracker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placement.tracker.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(BaseIntegrationTest.NoOpMailConfig.class)
public abstract class BaseIntegrationTest {

    @TestConfiguration
    static class NoOpMailConfig {
        @Bean
        @Primary
        EmailService testEmailService() {
            return new EmailService() {
                @Override public void sendVerificationEmail(String toEmail, String name, String token) {}
                @Override public void sendPasswordResetEmail(String toEmail, String name, String token) {}
                @Override public void sendApplicationStatusUpdate(String toEmail, String studentName, String companyName, String role, String newStatus) {}
                @Override public void sendDriveRegistrationConfirmation(String toEmail, String studentName, String companyName, String role, String driveDate) {}
                @Override public void sendOfferCongratulatoryEmail(String toEmail, String studentName, String companyName, String role, Double ctc) {}
                @Override public void sendGenericEmail(String toEmail, String subject, String body) {}
            };
        }
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected String registerStudentAndGetToken(String name, String email, String rollNumber,
                                                String department, double cgpa) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "password": "Password@123",
                  "rollNumber": "%s",
                  "department": "%s",
                  "course": "B.Tech",
                  "graduationYear": 2026,
                  "batch": "2022-2026",
                  "semester": 7,
                  "cgpa": %s
                }
                """.formatted(name, email, rollNumber, department, cgpa);

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }

    protected String registerAdminWithSecretAndGetToken(String name, String email, String employeeId) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "password": "AdminPassword@123",
                  "employeeId": "%s",
                  "designation": "TPO",
                  "department": "Placement Cell",
                  "registrationSecret": "test-admin-secret"
                }
                """.formatted(name, email, employeeId);

        MvcResult result = mockMvc.perform(post("/auth/register/admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }
}
