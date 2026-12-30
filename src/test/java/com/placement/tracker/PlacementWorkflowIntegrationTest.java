package com.placement.tracker;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlacementWorkflowIntegrationTest extends BaseIntegrationTest {

    @Test
    void fullPlacementLifecycleDriveApplyInterviewOfferAndRules() throws Exception {
        String adminToken = registerAdminWithSecretAndGetToken(
                "Workflow Admin", "wf.admin@example.com", "EMP-WF-1");
        String eligibleStudentToken = registerStudentAndGetToken(
                "Eligible Student", "wf.student@example.com", "WF001", "CSE", 8.7);
        String lowCgpaStudentToken = registerStudentAndGetToken(
                "Low CGPA Student", "wf.low@example.com", "WF002", "CSE", 6.1);

        // 1. Admin creates and verifies company
        MvcResult companyRes = mockMvc.perform(post("/admin/companies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Workflow Tech Ltd",
                                  "industry": "Software",
                                  "contactPerson": "HR Lead",
                                  "contactEmail": "hr@workflowtech.example.com",
                                  "contactPhone": "+91-9999999999"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long companyId = objectMapper.readTree(companyRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/admin/companies/" + companyId + "/verify")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"verificationStatus\":\"VERIFIED\",\"remarks\":\"Verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));

        // 2. Admin creates drive
        String deadline = LocalDate.now().plusDays(10).toString();
        String driveDate = LocalDate.now().plusDays(15).toString();
        MvcResult driveRes = mockMvc.perform(post("/admin/drives")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyId": %d,
                                  "jobRole": "Backend Engineer",
                                  "jobType": "FULL_TIME",
                                  "location": "Remote",
                                  "ctcOffered": 15.0,
                                  "minCgpa": 7.5,
                                  "maxBacklogs": 0,
                                  "eligibleDepartments": "CSE,IT",
                                  "eligibleBatches": "2022-2026",
                                  "registrationDeadline": "%s",
                                  "driveDate": "%s"
                                }
                                """.formatted(companyId, deadline, driveDate)))
                .andExpect(status().isCreated())
                .andReturn();
        long driveId = objectMapper.readTree(driveRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 3. Low CGPA student cannot apply -> 400
        mockMvc.perform(post("/student/drives/" + driveId + "/apply")
                        .header("Authorization", "Bearer " + lowCgpaStudentToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 4. Eligible student applies -> 201
        MvcResult applyRes = mockMvc.perform(post("/student/drives/" + driveId + "/apply")
                        .header("Authorization", "Bearer " + eligibleStudentToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("APPLIED"))
                .andReturn();
        long appId = objectMapper.readTree(applyRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 5. Duplicate application -> 409
        mockMvc.perform(post("/student/drives/" + driveId + "/apply")
                        .header("Authorization", "Bearer " + eligibleStudentToken))
                .andExpect(status().isConflict());

        // 6. Admin schedules interview
        mockMvc.perform(post("/admin/interviews")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": %d,
                                  "roundNumber": 1,
                                  "roundName": "Technical Interview 1",
                                  "roundType": "TECHNICAL",
                                  "scheduledAt": "2026-12-25T10:00:00",
                                  "durationMinutes": 60,
                                  "locationOrLink": "https://meet.example.com/tech1",
                                  "interviewerName": "Senior Engineer"
                                }
                                """.formatted(appId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.roundName").value("Technical Interview 1"));

        // Student sees scheduled interview
        mockMvc.perform(get("/student/interviews")
                        .header("Authorization", "Bearer " + eligibleStudentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].roundName").value("Technical Interview 1"));

        // 7. Admin issues offer
        MvcResult offerRes = mockMvc.perform(post("/admin/offers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": %d,
                                  "roleTitle": "Backend Engineer",
                                  "ctc": 15.0,
                                  "baseSalary": 13.0,
                                  "location": "Remote"
                                }
                                """.formatted(appId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        long offerId = objectMapper.readTree(offerRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 8. Student accepts offer
        mockMvc.perform(post("/student/offers/" + offerId + "/respond")
                        .header("Authorization", "Bearer " + eligibleStudentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accept\":true,\"remarks\":\"Excited to join!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        // 9. Audit trail has APPLIED -> INTERVIEW_SCHEDULED -> OFFER_RECEIVED -> OFFER_ACCEPTED
        MvcResult historyRes = mockMvc.perform(get("/student/applications/" + appId + "/history")
                        .header("Authorization", "Bearer " + eligibleStudentToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode history = objectMapper.readTree(historyRes.getResponse().getContentAsString()).path("data");
        assert history.size() == 4;
    }
}
