package com.smartcampus.controller;

import com.smartcampus.service.ReleveNotesService;
import com.smartcampus.service.ReleveNotesService.ReleveGenere;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Telechargement du releve de notes PDF (SMAR-18 / US-13) : Admin, ou l'etudiant concerne uniquement.
 */
@RestController
@RequestMapping("/api/notes/releve")
public class ReleveNotesController {

    private final ReleveNotesService releveNotesService;

    public ReleveNotesController(ReleveNotesService releveNotesService) {
        this.releveNotesService = releveNotesService;
    }

    @GetMapping("/{etudiantId}/pdf")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @etudiantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<byte[]> releve(@PathVariable Long etudiantId) {
        ReleveGenere releve = releveNotesService.releve(etudiantId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(releve.nomFichier()).build().toString())
                .body(releve.contenu());
    }
}
