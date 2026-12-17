package com.smartcampus.controller;

import com.smartcampus.dto.FeuilleNotesResponse;
import com.smartcampus.dto.ModuleSaisieResponse;
import com.smartcampus.dto.NoteRequest;
import com.smartcampus.dto.NoteResponse;
import com.smartcampus.service.NoteService;
import com.smartcampus.service.NoteService.NoteEnregistree;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Saisie et consultation des notes (SMAR-16 / US-11). Le droit de saisir les notes d'un module precis
 * (enseignant titulaire ou Admin) est verifie par {@link NoteService}.
 */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/modules")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<List<ModuleSaisieResponse>> modules(Authentication authentication) {
        return ResponseEntity.ok(noteService.modulesSaisissables(authentication.getName()));
    }

    @GetMapping("/module/{moduleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<FeuilleNotesResponse> feuille(@PathVariable Long moduleId, Authentication authentication) {
        return ResponseEntity.ok(noteService.feuille(moduleId, authentication.getName()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<NoteResponse> enregistrer(@Valid @RequestBody NoteRequest request,
                                                    Authentication authentication) {
        NoteEnregistree resultat = noteService.enregistrer(request, authentication.getName());
        if (!resultat.creee()) {
            return ResponseEntity.ok(resultat.note());
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(resultat.note().id())
                .toUri();
        return ResponseEntity.created(location).body(resultat.note());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<Void> supprimer(@PathVariable Long id, Authentication authentication) {
        noteService.supprimer(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/etudiant/{etudiantId}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('ETUDIANT') and @etudiantService.isOwner(#p0, authentication.name))")
    public ResponseEntity<List<NoteResponse>> notesEtudiant(@PathVariable Long etudiantId) {
        return ResponseEntity.ok(noteService.notesEtudiant(etudiantId));
    }
}
