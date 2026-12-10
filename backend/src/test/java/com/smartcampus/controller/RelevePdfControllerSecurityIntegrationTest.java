package com.smartcampus.controller;

import com.smartcampus.service.PdfGeneratorService;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.repository.EtudiantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RelevePdfControllerSecurityIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private EtudiantRepository etudiantRepository;
    @MockBean private PdfGeneratorService pdfGeneratorService;

    @Test
    void anonymousCannotDownloadAReport() throws Exception {
        mockMvc.perform(get("/api/notes/releve/15/pdf")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin@smartcampus.ma", roles = "ADMIN")
    void adminCanDownloadAPdf() throws Exception {
        when(pdfGeneratorService.generateOfficialTranscript(15L, "admin@smartcampus.ma"))
                .thenReturn("%PDF-test".getBytes(java.nio.charset.StandardCharsets.US_ASCII));

        mockMvc.perform(get("/api/notes/releve/15/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test
    @WithMockUser(username = "teacher@smartcampus.ma", roles = "ENSEIGNANT")
    void teacherCannotDownloadAStudentReport() throws Exception {
        mockMvc.perform(get("/api/notes/releve/15/pdf")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "smar18-pdf-owner@smartcampus.ma", roles = "ETUDIANT")
    void studentCanDownloadOnlyTheirOwnReport() throws Exception {
        Etudiant own = etudiantRepository.save(new Etudiant("Test", "Owner",
                "smar18-pdf-owner@smartcampus.ma", "hash", "SMAR18-PDF-OWN-001",
                LocalDate.of(2003, 5, 14), "INSCRIT", null));
        Etudiant other = etudiantRepository.save(new Etudiant("Test", "Other",
                "smar18-pdf-other@smartcampus.ma", "hash", "SMAR18-PDF-OTHER-001",
                LocalDate.of(2003, 5, 14), "INSCRIT", null));
        when(pdfGeneratorService.generateOfficialTranscript(own.getId(), "smar18-pdf-owner@smartcampus.ma"))
                .thenReturn("%PDF-test".getBytes(java.nio.charset.StandardCharsets.US_ASCII));

        mockMvc.perform(get("/api/notes/releve/" + own.getId() + "/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mockMvc.perform(get("/api/notes/releve/" + other.getId() + "/pdf"))
                .andExpect(status().isForbidden());
    }
}
