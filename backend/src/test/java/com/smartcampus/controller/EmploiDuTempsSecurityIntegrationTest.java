package com.smartcampus.controller;

import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.TypeSeance;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-15 : chaque profil ne consulte que son propre emploi du temps ; l'Admin consulte tous les profils.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmploiDuTempsSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SeanceRepository seanceRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @BeforeEach
    void planifierInf401() {
        Module inf401 = moduleRepository.findAll().stream()
                .filter(module -> module.getCode().equals("INF-401"))
                .findFirst()
                .orElseThrow();
        seanceRepository.save(new Seance(JourSemaine.MERCREDI, LocalTime.of(8, 30), LocalTime.of(10, 30), "A101",
                TypeSeance.COURS, inf401));
    }

    private Long enseignantDemo() {
        return enseignantRepository.findByEmail("enseignant@smartcampus.ma").orElseThrow().getId();
    }

    private Long etudiant(String email) {
        return etudiantRepository.findByEmail(email).orElseThrow().getId();
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherReadsOwnWeekButNotSomeoneElses() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/enseignant/" + enseignantDemo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seances[*].moduleCode", hasItem("INF-401")))
                .andExpect(jsonPath("$.semestres[*].code", hasItem("S7")));

        mockMvc.perform(get("/api/emplois-du-temps/enseignant/999999")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/emplois-du-temps/etudiant/" + etudiant("etudiant@smartcampus.ma")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentReadsTheTimetableOfTheirFiliereOnly() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/etudiant/" + etudiant("etudiant@smartcampus.ma")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seances[*].moduleCode", hasItem("INF-401")))
                .andExpect(jsonPath("$.seances[0].enseignantNomComplet").isNotEmpty());

        mockMvc.perform(get("/api/emplois-du-temps/etudiant/" + etudiant("etudiant2@smartcampus.ma")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/emplois-du-temps/enseignant/" + enseignantDemo()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminReadsAnyProfileAndUnknownIdsAreNotFound() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/enseignant/" + enseignantDemo()))
                .andExpect(status().isOk());
        // Omar est inscrit en GIND, filiere sans semestre planifie.
        mockMvc.perform(get("/api/emplois-du-temps/etudiant/" + etudiant("etudiant3@smartcampus.ma")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seances.length()").value(0));
        mockMvc.perform(get("/api/emplois-du-temps/enseignant/999999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/emplois-du-temps/etudiant/999999")).andExpect(status().isNotFound());
    }
}
