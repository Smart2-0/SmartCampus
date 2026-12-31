package com.smartcampus.controller;

import com.smartcampus.repository.EtudiantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SMAR-18 : le releve PDF est telechargeable par l'Admin et par l'etudiant concerne uniquement.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReleveNotesSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EtudiantRepository etudiantRepository;

    private Long id(String email) {
        return etudiantRepository.findByEmail(email).orElseThrow().getId();
    }

    @Test
    @WithMockUser(username = "etudiant@smartcampus.ma", roles = "ETUDIANT")
    void aStudentDownloadsTheirOwnTranscriptOnly() throws Exception {
        mockMvc.perform(get("/api/notes/releve/{id}/pdf", id("etudiant@smartcampus.ma")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("releve-notes-DEMO-ETU-001.pdf")))
                .andExpect(content().string(containsString("%PDF-")));
        mockMvc.perform(get("/api/notes/releve/{id}/pdf", id("etudiant2@smartcampus.ma")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void theAdminDownloadsAnyTranscript() throws Exception {
        mockMvc.perform(get("/api/notes/releve/{id}/pdf", id("etudiant3@smartcampus.ma")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mockMvc.perform(get("/api/notes/releve/{id}/pdf", 999999)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "enseignant@smartcampus.ma", roles = "ENSEIGNANT")
    void teachersCannotDownloadTranscripts() throws Exception {
        mockMvc.perform(get("/api/notes/releve/{id}/pdf", id("etudiant@smartcampus.ma")))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/notes/releve/{id}/pdf", 1)).andExpect(status().isUnauthorized());
    }
}
