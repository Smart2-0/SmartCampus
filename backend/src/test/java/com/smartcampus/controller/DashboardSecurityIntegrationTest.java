package com.smartcampus.controller;

import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Module;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.ModuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-19 : GET /api/dashboard/stats renvoie les indicateurs du profil connecte.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DashboardSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @BeforeEach
    void inf401AuTitulaireDeDemo() {
        Enseignant titulaire = enseignantRepository.findByEmail("enseignant@smartcampus.ma").orElseThrow();
        Module inf401 = moduleRepository.findAll().stream()
                .filter(module -> module.getCode().equals("INF-401"))
                .findFirst()
                .orElseThrow();
        inf401.setEnseignant(titulaire);
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void theAdminDashboard() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profil").value("ADMIN"))
                .andExpect(jsonPath("$.totalEtudiants").isNumber())
                .andExpect(jsonPath("$.totalEnseignants").isNumber())
                .andExpect(jsonPath("$.tauxReussite").isNumber())
                .andExpect(jsonPath("$.moyenneGenerale").isNumber())
                .andExpect(jsonPath("$.etudiantsParFiliere[*].filiere").value(hasItem("ILSI")));
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void theTeacherDashboard() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profil").value("ENSEIGNANT"))
                .andExpect(jsonPath("$.modules[*].code").value(hasItem("INF-401")));
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void theStudentDashboard() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profil").value("ETUDIANT"))
                .andExpect(jsonPath("$.dernierSemestre").value("S7 2026-2027"))
                .andExpect(jsonPath("$.derniereMoyenne").value(13.55))
                .andExpect(jsonPath("$.moyennesModules[?(@.code == 'INF-401')].moyenne").value(hasItem(14.9)));
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats")).andExpect(status().isUnauthorized());
    }
}
