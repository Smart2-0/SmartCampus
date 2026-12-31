package com.smartcampus.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Semestre;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SemestreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-14 : generation de l'emploi du temps et gestion des seances (contrat d'API, section 7).
 * Chaque test est annule en fin d'execution (@Transactional) pour ne pas polluer les autres classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlanificationControllerSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SemestreRepository semestreRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    private Long semestreIlsi(String code) {
        return semestreRepository.findAll().stream()
                .filter(semestre -> semestre.getCode().equals(code)
                        && semestre.getFiliere().getCode().equals("ILSI")
                        && semestre.getAnneeUniversitaire().equals("2026-2027"))
                .map(Semestre::getId)
                .findFirst()
                .orElseThrow();
    }

    private Long moduleId(String code) {
        return moduleRepository.findAll().stream()
                .filter(module -> module.getCode().equals(code))
                .map(Module::getId)
                .findFirst()
                .orElseThrow();
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminGeneratesAConflictFreeTimetableForTheDemoSemester() throws Exception {
        Long s7 = semestreIlsi("S7");

        String body = mockMvc.perform(post("/api/emplois-du-temps/generer/" + s7).param("remplacer", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semestreCode").value("S7"))
                .andExpect(jsonPath("$.seances[*].moduleCode", hasItems("INF-401", "INF-402")))
                .andReturn().getResponse().getContentAsString();

        JsonNode seances = objectMapper.readTree(body).get("seances");
        Set<String> creneauxDuSemestre = new HashSet<>();
        for (JsonNode seance : seances) {
            // Un meme groupe d'etudiants n'a jamais deux seances au meme moment.
            assertThat(creneauxDuSemestre.add(seance.get("jour").asText() + seance.get("heureDebut").asText()))
                    .isTrue();
            assertThat(seance.get("enseignantNomComplet").asText()).isNotBlank();
        }

        // Une seconde generation sans remplacement ne duplique rien.
        mockMvc.perform(post("/api/emplois-du-temps/generer/" + s7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seancesCreees").value(0))
                .andExpect(jsonPath("$.seances.length()").value(seances.size()));

        mockMvc.perform(get("/api/emplois-du-temps/semestre/" + s7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(seances.size()));
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void manualSessionInConflictIsRejectedThenAFreeOneIsCreatedAndDeleted() throws Exception {
        Long inf401 = moduleId("INF-401");
        Long inf402 = moduleId("INF-402");
        String libre = """
                { "jour": "VENDREDI", "heureDebut": "16:15", "heureFin": "18:15", "salle": "A101",
                  "typeSeance": "TD", "moduleId": %d }
                """.formatted(inf401);

        String created = mockMvc.perform(post("/api/seances").contentType(MediaType.APPLICATION_JSON).content(libre))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/seances/")))
                .andExpect(jsonPath("$.moduleCode").value("INF-401"))
                .andExpect(jsonPath("$.heureDebut").value("16:15:00"))
                .andReturn().getResponse().getContentAsString();
        long seanceId = objectMapper.readTree(created).get("id").asLong();

        // Meme creneau, meme enseignant (INF-402 est aussi affecte a l'enseignante de demo).
        mockMvc.perform(post("/api/seances").contentType(MediaType.APPLICATION_JSON).content("""
                        { "jour": "VENDREDI", "heureDebut": "17:00", "heureFin": "18:00", "salle": "B201",
                          "typeSeance": "COURS", "moduleId": %d }
                        """.formatted(inf402)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Conflit")));

        mockMvc.perform(delete("/api/seances/" + seanceId)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/seances/" + seanceId)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void invalidSessionPayloadIsRejected() throws Exception {
        mockMvc.perform(post("/api/seances").contentType(MediaType.APPLICATION_JSON).content("""
                        { "heureDebut": "08:30", "heureFin": "10:30", "salle": "", "typeSeance": "COURS" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.jour").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.moduleId").isNotEmpty());

        mockMvc.perform(post("/api/emplois-du-temps/generer/999999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/emplois-du-temps/configuration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salles").isNotEmpty())
                .andExpect(jsonPath("$.creneaux[0].debut").value("08:30:00"));
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCanReadASemesterTimetableButNotPlanIt() throws Exception {
        Long s7 = semestreIlsi("S7");
        mockMvc.perform(get("/api/emplois-du-temps/semestre/" + s7)).andExpect(status().isOk());
        mockMvc.perform(post("/api/emplois-du-temps/generer/" + s7)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/emplois-du-temps/configuration")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentCannotManageSessions() throws Exception {
        mockMvc.perform(post("/api/seances").contentType(MediaType.APPLICATION_JSON).content("""
                        { "jour": "LUNDI", "heureDebut": "08:30", "heureFin": "10:30", "salle": "A101",
                          "typeSeance": "COURS", "moduleId": 1 }
                        """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/seances/1")).andExpect(status().isForbidden());
    }

    @Test
    void anonymousRequestIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/emplois-du-temps/semestre/1")).andExpect(status().isUnauthorized());
    }
}
