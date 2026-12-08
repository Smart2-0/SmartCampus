package com.smartcampus.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmploiDuTempsSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCannotReadAnotherTeachersSemesterOptions() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/enseignant/999/semestres"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentCannotReadAnotherStudentsSemesterOptions() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/etudiant/999/semestres"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminCanReadSemesterTimetable() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/semestre/999"))
                .andExpect(status().isOk());
    }
}
