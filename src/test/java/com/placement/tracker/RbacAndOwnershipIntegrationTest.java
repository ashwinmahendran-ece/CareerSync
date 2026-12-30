package com.placement.tracker;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RbacAndOwnershipIntegrationTest extends BaseIntegrationTest {

    @Test
    void roleBasedAccessControlEnforced() throws Exception {
        String studentToken = registerStudentAndGetToken(
                "RBAC Student", "rbac.student@example.com", "RBAC001", "CSE", 8.5);
        String adminToken = registerAdminWithSecretAndGetToken(
                "RBAC Admin", "rbac.admin@example.com", "EMP-RBAC-1");

        // Student cannot access admin endpoints
        mockMvc.perform(get("/admin/dashboard")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/companies")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blocked Corp\"}"))
                .andExpect(status().isForbidden());

        // Admin cannot access student-only endpoints
        mockMvc.perform(get("/student/profile")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // Admin can access admin dashboard
        mockMvc.perform(get("/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void studentCannotAccessOrModifyAnotherStudentsDocumentOrApplication() throws Exception {
        String studentAToken = registerStudentAndGetToken(
                "Student A", "owner.a@example.com", "OWN001", "CSE", 8.8);
        String studentBToken = registerStudentAndGetToken(
                "Student B", "owner.b@example.com", "OWN002", "CSE", 8.4);

        MockMultipartFile pdf = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", "%PDF-1.4 dummy".getBytes());

        MvcResult uploadRes = mockMvc.perform(multipart("/student/documents")
                        .file(pdf)
                        .param("documentType", "RESUME")
                        .param("title", "Student A Resume")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isCreated())
                .andReturn();

        long docId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Student B cannot download Student A's document
        mockMvc.perform(get("/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Student B cannot delete Student A's document
        mockMvc.perform(delete("/student/documents/" + docId)
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Student A can download their own document
        mockMvc.perform(get("/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk());
    }
}
