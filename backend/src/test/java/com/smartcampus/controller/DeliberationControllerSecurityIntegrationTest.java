package com.smartcampus.controller;

import com.smartcampus.entity.Semestre;
import com.smartcampus.repository.SemestreRepository;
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
 * SMAR-17 : la deliberation d'un semestre est reservee a l'Admin et reprend le calcul de l'historique.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DeliberationControllerSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SemestreRepository semestreRepository;

    private Long s7Ilsi;

    @BeforeEach
    void semestreDeDemo() {
        s7Ilsi = semestreRepository.findAll().stream()
                .filter(semestre -> semestre.getCode().equals("S7") && semestre.getFiliere().getCode().equals("ILSI"))
                .map(Semestre::getId)
                .findFirst()
                .orElseThrow();
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void theAdminDeliberatesASemester() throws Exception {
        mockMvc.perform(get("/api/deliberations/semestre/{id}", s7Ilsi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semestreCode").value("S7"))
                .andExpect(jsonPath("$.modules[*].code").value(hasItem("INF-401")))
                .andExpect(jsonPath("$.resultats[?(@.cne == 'DEMO-ETU-001')].moyenneSemestre").value(hasItem(13.55)))
                .andExpect(jsonPath("$.resultats[?(@.cne == 'DEMO-ETU-001')].statutDeliberation").value(hasItem("ADMIS")))
                .andExpect(jsonPath("$.synthese.effectif").isNumber());
        mockMvc.perform(get("/api/deliberations/semestre/{id}", 999999)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teachersCannotDeliberate() throws Exception {
        mockMvc.perform(get("/api/deliberations/semestre/{id}", s7Ilsi)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentsCannotDeliberate() throws Exception {
        mockMvc.perform(get("/api/deliberations/semestre/{id}", s7Ilsi)).andExpect(status().isForbidden());
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/deliberations/semestre/{id}", s7Ilsi)).andExpect(status().isUnauthorized());
    }
}
