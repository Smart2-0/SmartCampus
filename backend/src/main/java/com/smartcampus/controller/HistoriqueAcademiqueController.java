package com.smartcampus.controller;

import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.service.HistoriqueAcademiqueService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consultation de l'historique academique (SMAR-10) : Admin, ou l'etudiant concerne uniquement.
 */
@RestController
@RequestMapping("/api/etudiants")
public class HistoriqueAcademiqueController {

    private final HistoriqueAcademiqueService historiqueAcademiqueService;

    public HistoriqueAcademiqueController(HistoriqueAcademiqueService historiqueAcademiqueService) {
        this.historiqueAcademiqueService = historiqueAcademiqueService;
    }

    @GetMapping("/{id}/historique")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @etudiantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<HistoriqueAcademiqueResponse> historique(@PathVariable Long id) {
        return ResponseEntity.ok(historiqueAcademiqueService.historique(id));
    }
}
