package com.smartcampus.controller;

import com.jayway.jsonpath.JsonPath;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.Module;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.repository.ModuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-16 : saisie des notes reservee a l'enseignant titulaire du module (ou a l'Admin), notes entre 0 et 20.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NoteControllerSecurityIntegrationTest {

    private static final String ENSEIGNANT = "enseignant@smartcampus.ma";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private EtudiantRepository etudiantRepository;

    private Module inf401;
    private Module inf403;
    private Etudiant youssef;
    private Etudiant salma;
    private Etudiant omar;

    @BeforeEach
    void etatConnu() {
        // D'autres classes de test modifient les donnees de demo : on fixe l'etat utile (annule apres chaque test).
        Enseignant titulaire = enseignantRepository.findByEmail(ENSEIGNANT).orElseThrow();
        inf401 = module("INF-401");
        inf401.setEnseignant(titulaire);
        inf403 = module("INF-403");
        inf403.setEnseignant(null);
        youssef = etudiantRepository.findByEmail("etudiant@smartcampus.ma").orElseThrow();
        salma = etudiantRepository.findByEmail("etudiant2@smartcampus.ma").orElseThrow();
        salma.setActif(true);
        salma.setFiliere(inf401.getSemestre().getFiliere());
        omar = etudiantRepository.findByEmail("etudiant3@smartcampus.ma").orElseThrow();
        omar.setActif(true);
    }

    @Test
    @WithMockUser(username = ENSEIGNANT, roles = "ENSEIGNANT")
    void theTitularCreatesThenCompletesANote() throws Exception {
        saisir(salma.getId(), inf401.getId(), "12", "null")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/notes/")))
                .andExpect(jsonPath("$.noteCC").value(12.0))
                .andExpect(jsonPath("$.moyenneModule").value(nullValue()))
                .andExpect(jsonPath("$.saisiePar").value("Salma Bennani"));

        saisir(salma.getId(), inf401.getId(), "12", "14")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moyenneModule").value(13.2))
                .andExpect(jsonPath("$.statutDeliberation").value("ADMIS"));

        mockMvc.perform(get("/api/notes/module/{id}", inf401.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.module.code").value("INF-401"))
                .andExpect(jsonPath("$.lignes[?(@.cne == 'DEMO-ETU-001')].noteCC").value(hasItem(14.0)))
                .andExpect(jsonPath("$.lignes[?(@.cne == 'DEMO-ETU-002')].moyenneModule").value(hasItem(13.2)))
                .andExpect(jsonPath("$.lignes[*].cne").value(not(hasItem("DEMO-ETU-003"))));
    }

    @Test
    @WithMockUser(username = ENSEIGNANT, roles = "ENSEIGNANT")
    void aTeacherOnlyGradesTheirOwnModules() throws Exception {
        mockMvc.perform(get("/api/notes/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code").value(hasItem("INF-401")))
                .andExpect(jsonPath("$[*].code").value(not(hasItem("INF-403"))));

        mockMvc.perform(get("/api/notes/module/{id}", inf403.getId())).andExpect(status().isForbidden());
        saisir(youssef.getId(), inf403.getId(), "10", "10").andExpect(status().isForbidden());
        mockMvc.perform(get("/api/notes/module/{id}", 999999)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = ENSEIGNANT, roles = "ENSEIGNANT")
    void gradesMustBeBetween0And20() throws Exception {
        saisir(salma.getId(), inf401.getId(), "21", "10")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.noteCC").exists());
        saisir(salma.getId(), inf401.getId(), "10", "-1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.noteExamen").exists());
        saisir(salma.getId(), inf401.getId(), "12.345", "10")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.noteCC").value(containsString("décimales")));
        saisir(salma.getId(), inf401.getId(), "null", "null")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.auMoinsUneNote").exists());
    }

    @Test
    @WithMockUser(username = ENSEIGNANT, roles = "ENSEIGNANT")
    void aStudentOutsideTheFiliereIsRefused() throws Exception {
        saisir(omar.getId(), inf401.getId(), "12", "12")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("n'est pas inscrit")));
        saisir(999999L, inf401.getId(), "12", "12").andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = ENSEIGNANT, roles = "ENSEIGNANT")
    void theTitularDeletesANote() throws Exception {
        String reponse = saisir(salma.getId(), inf401.getId(), "8", "9")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(reponse, "$.id");

        mockMvc.perform(delete("/api/notes/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/notes/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void theAdminGradesAnyModule() throws Exception {
        mockMvc.perform(get("/api/notes/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code").value(hasItem("INF-403")));
        saisir(salma.getId(), inf403.getId(), "7", "8")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statutDeliberation").value("AJOURNE"));
        mockMvc.perform(get("/api/notes/etudiant/{id}", youssef.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].moduleCode").value(hasItem("INF-401")));
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void aStudentReadsOnlyTheirOwnNotesAndCannotGrade() throws Exception {
        mockMvc.perform(get("/api/notes/etudiant/{id}", youssef.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].moduleCode").value(hasItem("INF-401")));
        mockMvc.perform(get("/api/notes/etudiant/{id}", salma.getId())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/notes/modules")).andExpect(status().isForbidden());
        saisir(youssef.getId(), inf401.getId(), "20", "20").andExpect(status().isForbidden());
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/notes/modules")).andExpect(status().isUnauthorized());
    }

    private ResultActions saisir(Long etudiantId, Long moduleId, String noteCC, String noteExamen) throws Exception {
        String corps = """
                {"etudiantId": %d, "moduleId": %d, "noteCC": %s, "noteExamen": %s}
                """.formatted(etudiantId, moduleId, noteCC, noteExamen);
        return mockMvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private Module module(String code) {
        return moduleRepository.findAll().stream()
                .filter(module -> module.getCode().equals(code))
                .findFirst()
                .orElseThrow();
    }
}
