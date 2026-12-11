package com.smartcampus.controller;

import com.smartcampus.entity.Etudiant;
import com.smartcampus.repository.EtudiantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-10 : l'historique academique n'est visible que par l'Admin et par l'etudiant concerne.
 * S'appuie sur les donnees de demonstration du DataSeeder (S7 complet, S8 incomplet).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HistoriqueAcademiqueSecurityIntegrationTest {

    private static final String DEMO_STUDENT = "etudiant@smartcampus.ma";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EtudiantRepository etudiantRepository;

    private Long demoStudentId() {
        return etudiantRepository.findByEmail(DEMO_STUDENT).orElseThrow().getId();
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminReadsConsolidatedHistoryOfAStudent() throws Exception {
        mockMvc.perform(get("/api/etudiants/" + demoStudentId() + "/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cne").value("DEMO-ETU-001"))
                .andExpect(jsonPath("$.filiere").value("ILSI - Ingenierie Logicielle et Systemes Intelligents"))
                .andExpect(jsonPath("$.semestres[0].semestreCode").value("S7"))
                .andExpect(jsonPath("$.semestres[0].complet").value(true))
                .andExpect(jsonPath("$.semestres[0].moyenneSemestre").value(13.55))
                .andExpect(jsonPath("$.semestres[0].statutDeliberation").value("ADMIS"))
                .andExpect(jsonPath("$.semestres[0].notes[0].moduleIntitule").value("Architecture Microservices"))
                .andExpect(jsonPath("$.semestres[0].notes[0].moyenneModule").value(14.9))
                .andExpect(jsonPath("$.semestres[0].notes[0].statut").value("ADMIS"))
                .andExpect(jsonPath("$.semestres[1].semestreCode").value("S8"))
                .andExpect(jsonPath("$.semestres[1].complet").value(false))
                .andExpect(jsonPath("$.semestres[1].moyenneSemestre").doesNotExist())
                .andExpect(jsonPath("$.semestres[1].statutDeliberation").doesNotExist());
    }

    @Test
    @WithMockUser(username = DEMO_STUDENT, roles = "ETUDIANT")
    void studentReadsOwnHistoryOnly() throws Exception {
        Etudiant other = etudiantRepository.findByEmail("etudiant2@smartcampus.ma").orElseThrow();

        mockMvc.perform(get("/api/etudiants/" + demoStudentId() + "/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cne").value("DEMO-ETU-001"));

        mockMvc.perform(get("/api/etudiants/" + other.getId() + "/historique"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCannotReadAcademicHistory() throws Exception {
        mockMvc.perform(get("/api/etudiants/" + demoStudentId() + "/historique"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/etudiants/1/historique"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void unknownStudentReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/etudiants/999999/historique"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminCanListDeactivatedStudentsOnDemandAndReadTheirHistory() throws Exception {
        Etudiant inactive = new Etudiant("Ancien", "Etudiant", "smar10-inactif@smartcampus.ma", "hash",
                "SMAR10-INACTIF-001", LocalDate.of(2001, 1, 10), "DIPLOME", null);
        inactive.setActif(false);
        inactive = etudiantRepository.save(inactive);

        mockMvc.perform(get("/api/etudiants").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].cne", not(hasItem("SMAR10-INACTIF-001"))));

        mockMvc.perform(get("/api/etudiants").param("size", "100").param("inclureInactifs", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].cne", hasItem("SMAR10-INACTIF-001")));

        mockMvc.perform(get("/api/etudiants/" + inactive.getId() + "/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actif").value(false));
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCannotListDeactivatedStudents() throws Exception {
        Etudiant inactive = new Etudiant("Ancien", "Enseigne", "smar10-inactif2@smartcampus.ma", "hash",
                "SMAR10-INACTIF-002", LocalDate.of(2001, 1, 10), "DIPLOME", null);
        inactive.setActif(false);
        etudiantRepository.save(inactive);

        mockMvc.perform(get("/api/etudiants").param("size", "100").param("inclureInactifs", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].cne", not(hasItem("SMAR10-INACTIF-002"))));
    }
}
