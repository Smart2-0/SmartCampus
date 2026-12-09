package com.smartcampus.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.entity.Role;
import com.smartcampus.entity.Utilisateur;
import com.smartcampus.repository.UtilisateurRepository;
import com.smartcampus.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Test
    void loginWithSeededAdminReturnsJwtAndAllowsAccessingMe() throws Exception {
        String body = """
                {
                  "email": "admin@smartcampus.ma",
                  "motDePasse": "Admin@2026"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.email").value("admin@smartcampus.ma"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.get("token").asText();

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@smartcampus.ma"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.actif").value(true));
    }

    @Test
    void loginWithWrongPasswordReturnsUnauthorized() throws Exception {
        String body = """
                {
                  "email": "enseignant@smartcampus.ma",
                  "motDePasse": "MauvaisMotDePasse"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect"));
    }

    @Test
    void loginWithInvalidPayloadReturnsBadRequest() throws Exception {
        String body = """
                {
                  "email": "pas-un-email",
                  "motDePasse": ""
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.email").isNotEmpty())
                .andExpect(jsonPath("$.validationErrors.motDePasse").isNotEmpty());
    }

    @Test
    void loginWithDisabledUserReturnsForbidden() throws Exception {
        if (!utilisateurRepository.existsByEmail("disabled@smartcampus.ma")) {
            utilisateurRepository.save(new Utilisateur(
                    "Test",
                    "Inactif",
                    "disabled@smartcampus.ma",
                    passwordEncoder.encode("Pass@2026"),
                    Role.ETUDIANT,
                    false
            ));
        }

        String body = """
                {
                  "email": "disabled@smartcampus.ma",
                  "motDePasse": "Pass@2026"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Ce compte utilisateur est désactivé"));
    }

    @Test
    void meWithoutOrWithInvalidTokenIsRejected() throws Exception {
        // 401 (et non 403) : le frontend ferme alors la session et renvoie vers la connexion.
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenOfAnExistingAccountGets401() throws Exception {
        String expiredToken = new JwtService(jwtSecret, -1000L).generateToken(
                User.withUsername("admin@smartcampus.ma").password("unused").authorities("ROLE_ADMIN").build());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/filieres")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
        // Les routes publiques restent accessibles meme avec un jeton expire
        mockMvc.perform(get("/api/health")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isOk());
    }
}
