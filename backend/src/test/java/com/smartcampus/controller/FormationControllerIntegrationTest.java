package com.smartcampus.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FormationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminCanManageFilieresSemestresAndModulesEndToEnd() throws Exception {
        String adminToken = loginAndGetToken("admin@smartcampus.ma", "Admin@2026");

        // 1. Creation filiere (201 Created) + lecture (200 OK)
        MvcResult filiereCreated = mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "mql",
                                  "intitule": "Master Qualite Logicielle",
                                  "description": "Parcours test"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("MQL"))
                .andExpect(jsonPath("$.intitule").value("Master Qualite Logicielle"))
                .andReturn();
        long filiereId = extractId(filiereCreated);

        mockMvc.perform(get("/api/filieres/" + filiereId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MQL"));

        mockMvc.perform(put("/api/filieres/" + filiereId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "MQL-2",
                                  "intitule": "Master Qualite Logicielle Avancee",
                                  "description": "Description mise a jour"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MQL-2"))
                .andExpect(jsonPath("$.intitule").value("Master Qualite Logicielle Avancee"));

        // 2. Creation semestre rattache (201 Created) + filtre par filiereId
        MvcResult semestreCreated = mockMvc.perform(post("/api/semestres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "s1",
                                  "anneeUniversitaire": "2026-2027",
                                  "filiereId": %d
                                }
                                """.formatted(filiereId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("S1"))
                .andExpect(jsonPath("$.filiereId").value(filiereId))
                .andExpect(jsonPath("$.filiereCode").value("MQL-2"))
                .andReturn();
        long semestreId = extractId(semestreCreated);

        mockMvc.perform(get("/api/semestres")
                        .param("filiereId", String.valueOf(filiereId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(semestreId));

        mockMvc.perform(put("/api/semestres/" + semestreId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "S2",
                                  "anneeUniversitaire": "2026-2027",
                                  "filiereId": %d
                                }
                                """.formatted(filiereId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("S2"));

        // 3. Creation module rattache (201 Created) + filtres semestreId / filiereId
        MvcResult moduleCreated = mockMvc.perform(post("/api/modules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "mql-101",
                                  "intitule": "Tests Automatises",
                                  "coefficient": 2.5,
                                  "credits": 5,
                                  "semestreId": %d
                                }
                                """.formatted(semestreId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("MQL-101"))
                .andExpect(jsonPath("$.semestreId").value(semestreId))
                .andExpect(jsonPath("$.filiereId").value(filiereId))
                .andReturn();
        long moduleId = extractId(moduleCreated);

        mockMvc.perform(get("/api/modules")
                        .param("semestreId", String.valueOf(semestreId))
                        .param("filiereId", String.valueOf(filiereId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(moduleId));

        long enseignantId = demoTeacherId(adminToken);
        mockMvc.perform(put("/api/modules/" + moduleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "MQL-102",
                                  "intitule": "Qualite et DevOps",
                                  "coefficient": 3.0,
                                  "credits": 6,
                                  "semestreId": %d,
                                  "enseignantId": %d
                                }
                                """.formatted(semestreId, enseignantId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MQL-102"))
                .andExpect(jsonPath("$.credits").value(6))
                .andExpect(jsonPath("$.enseignantId").value(enseignantId))
                .andExpect(jsonPath("$.enseignantNomComplet").isNotEmpty());

        // Le module affecte depuis l'ecran Formations apparait cote enseignant (US-07 / US-08)
        mockMvc.perform(get("/api/enseignants/" + enseignantId + "/modules")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", hasItem("MQL-102")));

        // 4. Protection a la suppression tant qu'il y a des enfants (409 Conflict)
        mockMvc.perform(delete("/api/semestres/" + semestreId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(delete("/api/filieres/" + filiereId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 5. Suppression dans l'ordre inverse (204 No Content)
        mockMvc.perform(delete("/api/modules/" + moduleId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/semestres/" + semestreId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/filieres/" + filiereId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void etudiantAndEnseignantCanReadSeededDataButReceiveForbiddenOnMutations() throws Exception {
        String enseignantToken = loginAndGetToken("enseignant@smartcampus.ma", "Enseignant@2026");
        String etudiantToken = loginAndGetToken("etudiant@smartcampus.ma", "Etudiant@2026");

        // Lecture autorisee (200 OK) sur les donnees inserees par DataSeeder
        for (String token : new String[]{enseignantToken, etudiantToken}) {
            mockMvc.perform(get("/api/filieres").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(2)))
                    .andExpect(jsonPath("$[*].code", hasItem("ILSI")));

            mockMvc.perform(get("/api/semestres").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(2)));

            mockMvc.perform(get("/api/modules").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(4)));

            // Ecriture interdite (403 Forbidden)
            mockMvc.perform(post("/api/filieres")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "code": "TEST", "intitule": "Test" }
                                    """))
                    .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/semestres/1")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "code": "S7", "anneeUniversitaire": "2026-2027", "filiereId": 1 }
                                    """))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/modules/1")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void validationDuplicateAndNotFoundErrorsReturnExpectedHttpStatuses() throws Exception {
        String adminToken = loginAndGetToken("admin@smartcampus.ma", "Admin@2026");

        // 400 Bad Request sur payload invalide
        mockMvc.perform(post("/api/modules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "",
                                  "intitule": "",
                                  "coefficient": -1.0,
                                  "credits": 0,
                                  "semestreId": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.code").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.coefficient").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.credits").isNotEmpty());

        // 400 Bad Request sur code de semestre ou annee universitaire mal formes
        mockMvc.perform(post("/api/semestres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "Semestre 7", "anneeUniversitaire": "26-27", "filiereId": %d }
                                """.formatted(filiereIdByCode(adminToken, "ILSI"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.code").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.anneeUniversitaire").isNotEmpty());

        mockMvc.perform(post("/api/semestres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "S9", "anneeUniversitaire": "2026-2028", "filiereId": %d }
                                """.formatted(filiereIdByCode(adminToken, "ILSI"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 409 Conflict sur doublon de filiere (ILSI deja insere par DataSeeder)
        mockMvc.perform(post("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "ilsi", "intitule": "Doublon" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").isNotEmpty());

        // 409 Conflict sur doublon de module (INF-401 deja insere par DataSeeder)
        mockMvc.perform(post("/api/modules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "inf-401",
                                  "intitule": "Doublon",
                                  "coefficient": 1.0,
                                  "credits": 2,
                                  "semestreId": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 404 Not Found sur ressources inexistantes
        mockMvc.perform(get("/api/filieres/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/semestres/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/modules/99999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/modules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "INF-999",
                                  "intitule": "Orphelin",
                                  "coefficient": 1.0,
                                  "credits": 2,
                                  "semestreId": 99999
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 409 Conflict sur doublon de semestre (S7 / 2026-2027 deja sur ILSI)
        MvcResult ilsiRes = mockMvc.perform(get("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode filieres = objectMapper.readTree(ilsiRes.getResponse().getContentAsString());
        long ilsiId = -1L;
        for (JsonNode filiereNode : filieres) {
            if ("ILSI".equals(filiereNode.get("code").asText())) {
                ilsiId = filiereNode.get("id").asLong();
                break;
            }
        }

        mockMvc.perform(post("/api/semestres")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "s7",
                                  "anneeUniversitaire": "2026-2027",
                                  "filiereId": %d
                                }
                                """.formatted(ilsiId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Requete non authentifiee rejetee
        mockMvc.perform(get("/api/filieres"))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "motDePasse": "%s" }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private long demoTeacherId(String adminToken) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/enseignants")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        for (JsonNode enseignant : objectMapper.readTree(result.getResponse().getContentAsString())) {
            if ("ENS-DEMO-001".equals(enseignant.path("matricule").asText())) {
                return enseignant.get("id").asLong();
            }
        }
        throw new AssertionError("Enseignant de demonstration ENS-DEMO-001 absent");
    }

    private long filiereIdByCode(String adminToken, String code) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/filieres")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        for (JsonNode filiere : objectMapper.readTree(result.getResponse().getContentAsString())) {
            if (code.equals(filiere.path("code").asText())) {
                return filiere.get("id").asLong();
            }
        }
        throw new AssertionError("Filiere " + code + " absente");
    }

    private long extractId(MvcResult result) throws Exception {
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
