package com.smartcampus.controller;

import com.smartcampus.dto.EmploiDuTempsResponse;
import com.smartcampus.service.EmploiDuTempsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * SMAR-15 (US-10) : emploi du temps hebdomadaire de l'enseignant ou de l'etudiant connecte
 * (contrat d'API, section 7.2). L'Admin peut consulter celui de n'importe quel profil.
 */
@RestController
@RequestMapping("/api/emplois-du-temps")
public class EmploiDuTempsController {

    private final EmploiDuTempsService emploiDuTempsService;

    public EmploiDuTempsController(EmploiDuTempsService emploiDuTempsService) {
        this.emploiDuTempsService = emploiDuTempsService;
    }

    @GetMapping("/enseignant/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ENSEIGNANT') and @enseignantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<EmploiDuTempsResponse> enseignant(
            @PathVariable Long id,
            @RequestParam(required = false) Long semestreId
    ) {
        return ResponseEntity.ok(emploiDuTempsService.emploiEnseignant(id, semestreId));
    }

    @GetMapping("/etudiant/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @etudiantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<EmploiDuTempsResponse> etudiant(
            @PathVariable Long id,
            @RequestParam(required = false) Long semestreId
    ) {
        return ResponseEntity.ok(emploiDuTempsService.emploiEtudiant(id, semestreId));
    }
}
