package com.smartcampus.controller;

import com.smartcampus.entity.Etudiant;
import com.smartcampus.repository.EtudiantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EtudiantControllerSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminCanCreateStudentAndReceivesSafeProfile() throws Exception {
        String payload = """
                {
                  "nom": "El Amrani",
                  "prenom": "Youssef",
                  "email": "smar9-admin-test@smartcampus.ma",
                  "motDePasse": "Etudiant@2026",
                  "cne": "SMAR9-ADMIN-001",
                  "dateNaissance": "2003-05-14",
                  "statutAcademique": "INSCRIT"
                }
                """;

        mockMvc.perform(post("/api/etudiants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").doesNotExist())
                .andExpect(jsonPath("$.cne").value("SMAR9-ADMIN-001"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist());
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCanListStudents() throws Exception {
        mockMvc.perform(get("/api/etudiants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentCannotListAllStudents() throws Exception {
        mockMvc.perform(get("/api/etudiants"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "smar9-own-test@smartcampus.ma", roles = "ETUDIANT")
    void studentCanReadOnlyTheirOwnRecord() throws Exception {
        Etudiant own = etudiantRepository.save(new Etudiant(
                "Test", "Own", "smar9-own-test@smartcampus.ma", "hash",
                "SMAR9-OWN-001", LocalDate.of(2003, 5, 14), "INSCRIT", null
        ));
        Etudiant other = etudiantRepository.save(new Etudiant(
                "Test", "Other", "smar9-other-test@smartcampus.ma", "hash",
                "SMAR9-OTHER-001", LocalDate.of(2003, 5, 14), "INSCRIT", null
        ));

        mockMvc.perform(get("/api/etudiants/" + own.getId()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/etudiants/" + other.getId()))
                .andExpect(status().isForbidden());
    }
}

