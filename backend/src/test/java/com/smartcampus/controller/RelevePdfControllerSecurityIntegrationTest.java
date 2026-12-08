package com.smartcampus.controller;

import com.smartcampus.service.PdfGeneratorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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
}
