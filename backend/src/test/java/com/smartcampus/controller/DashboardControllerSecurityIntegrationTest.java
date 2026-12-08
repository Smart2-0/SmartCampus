package com.smartcampus.controller;

import com.smartcampus.dto.DashboardStatsResponse;
import com.smartcampus.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardControllerSecurityIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @MockBean private DashboardService dashboardService;

    @Test
    void anonymousRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminCanReadAdminDashboard() throws Exception {
        allow("admin@smartcampus.ma", "ADMIN");
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    @WithMockUser(username = "prof@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCanReadTeacherDashboard() throws Exception {
        allow("prof@smartcampus.ma", "ENSEIGNANT");
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ENSEIGNANT"));
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentCanReadStudentDashboard() throws Exception {
        allow("etudiant@smartcampus.ma", "ETUDIANT");
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ETUDIANT"));
    }

    @Test
    void roleOutsideTheThreeProfilesIsForbidden() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats").with(user("auditeur").roles("AUDITEUR")))
                .andExpect(status().isForbidden());
    }

    private void allow(String email, String role) {
        when(dashboardService.getStats(email)).thenReturn(new DashboardStatsResponse(
                role, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, Instant.now()));
    }
}
