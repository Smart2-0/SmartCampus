package com.smartcampus.controller;

import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.service.NoteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/etudiants")
public class HistoriqueAcademiqueController {
    private final NoteService noteService;

    public HistoriqueAcademiqueController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/{id}/historique")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @etudiantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<HistoriqueAcademiqueResponse> academicHistory(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(noteService.academicHistory(id, authentication.getName()));
    }
}
