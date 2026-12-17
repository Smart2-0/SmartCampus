package com.smartcampus.controller;

import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.Module;
import com.smartcampus.repository.EnseignantRepository;
import com.smartcampus.repository.ModuleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-12 : CRUD des profils enseignants et affectation des modules (contrat d'API, section 5).
 * S'appuie sur l'enseignante de demonstration (INF-401 et INF-402 affectes par le DataSeeder).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnseignantControllerSecurityIntegrationTest {

    private static final String DEMO_TEACHER = "enseignant@smartcampus.ma";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EnseignantRepository enseignantRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    private Long demoTeacherId() {
        return enseignantRepository.findByEmail(DEMO_TEACHER).orElseThrow().getId();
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
    void adminCreatesTeacherProfileWithModulesInOneRequest() throws Exception {
        String payload = """
                {
                  "nom": "Alaoui",
                  "prenom": "Karim",
                  "email": "smar12-create@smartcampus.ma",
                  "motDePasse": "Enseignant@2026",
                  "matricule": "smar12-ens-01",
                  "specialite": "Genie Logiciel",
                  "grade": "Professeur Habilite",
                  "moduleIds": [%d]
                }
                """.formatted(moduleId("INF-404"));

        mockMvc.perform(post("/api/enseignants").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/enseignants/")))
                .andExpect(jsonPath("$.matricule").value("SMAR12-ENS-01"))
                .andExpect(jsonPath("$.specialite").value("Genie Logiciel"))
                .andExpect(jsonPath("$.modules[0].code").value("INF-404"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist());

        mockMvc.perform(get("/api/enseignants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("smar12-create@smartcampus.ma")));
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void moduleTaughtByAnotherTeacherCannotBeAssignedAgain() throws Exception {
        Enseignant other = enseignantRepository.save(new Enseignant("Idrissi", "Nadia",
                "smar12-other@smartcampus.ma", "hash", "SMAR12-ENS-02", "IA", "MCA"));

        mockMvc.perform(put("/api/enseignants/" + other.getId() + "/modules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"moduleIds\": [" + moduleId("INF-401") + "] }"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("INF-401")));
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void invalidPayloadIsRejected() throws Exception {
        mockMvc.perform(post("/api/enseignants").contentType(MediaType.APPLICATION_JSON).content("""
                        { "nom": "", "prenom": "X", "email": "pas-un-email", "motDePasse": "court",
                          "matricule": "", "specialite": "", "grade": "" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.matricule").exists());
    }

    @Test
    @WithMockUser(username = DEMO_TEACHER, roles = "ENSEIGNANT")
    void teacherReadsOwnProfileAndModulesOnly() throws Exception {
        Enseignant other = enseignantRepository.save(new Enseignant("Fassi", "Omar",
                "smar12-colleague@smartcampus.ma", "hash", "SMAR12-ENS-03", "Reseaux", "PA"));

        mockMvc.perform(get("/api/enseignants/" + demoTeacherId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matricule").value("ENS-DEMO-001"));
        mockMvc.perform(get("/api/enseignants/" + demoTeacherId() + "/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", hasItem("INF-401")));

        mockMvc.perform(get("/api/enseignants/" + other.getId())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/enseignants")).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/enseignants/" + demoTeacherId() + "/modules")
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"moduleIds\": [] }"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void studentCannotAccessTeachers() throws Exception {
        mockMvc.perform(get("/api/enseignants")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/enseignants/" + demoTeacherId())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void accountsApiNoLongerCreatesTeachersWithoutProfile() throws Exception {
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("""
                        { "nom": "Sans", "prenom": "Profil", "email": "smar12-sans-profil@smartcampus.ma",
                          "motDePasse": "Compte@2026", "role": "ENSEIGNANT" }
                        """))
                .andExpect(status().isBadRequest());
    }
}
