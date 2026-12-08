package com.smartcampus.controller;

import com.smartcampus.service.PdfGeneratorService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notes/releve")
public class RelevePdfController {
    private final PdfGeneratorService pdfGeneratorService;

    public RelevePdfController(PdfGeneratorService pdfGeneratorService) {
        this.pdfGeneratorService = pdfGeneratorService;
    }

    @GetMapping("/{etudiantId}/pdf")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @etudiantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<byte[]> download(@PathVariable Long etudiantId, Authentication authentication) {
        byte[] pdf = pdfGeneratorService.generateOfficialTranscript(etudiantId, authentication.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("releve-notes-" + etudiantId + ".pdf").build().toString())
                .body(pdf);
    }
}
