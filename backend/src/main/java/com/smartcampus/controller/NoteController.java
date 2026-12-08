package com.smartcampus.controller;

import com.smartcampus.dto.ModuleOptionResponse;
import com.smartcampus.dto.MoyenneSemestreResponse;
import com.smartcampus.dto.NoteMutationResult;
import com.smartcampus.dto.NoteRequest;
import com.smartcampus.dto.NoteResponse;
import com.smartcampus.dto.SemestreOptionResponse;
import com.smartcampus.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
public class NoteController {
    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/modules")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<List<ModuleOptionResponse>> modules(Authentication authentication) {
        return ResponseEntity.ok(noteService.modulesForCurrentUser(authentication.getName()));
    }

    @GetMapping("/module/{moduleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<List<NoteResponse>> notesByModule(@PathVariable Long moduleId,
                                                            Authentication authentication) {
        return ResponseEntity.ok(noteService.notesByModule(moduleId, authentication.getName()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<NoteResponse> save(@Valid @RequestBody NoteRequest request,
                                             Authentication authentication) {
        NoteMutationResult result = noteService.saveNote(request, authentication.getName());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.note());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT')")
    public ResponseEntity<NoteResponse> update(@PathVariable Long id,
                                               @Valid @RequestBody NoteRequest request,
                                               Authentication authentication) {
        return ResponseEntity.ok(noteService.updateNote(id, request, authentication.getName()));
    }

    @GetMapping("/etudiant/{etudiantId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'ETUDIANT')")
    public ResponseEntity<List<NoteResponse>> notesByStudent(@PathVariable Long etudiantId,
                                                             Authentication authentication) {
        return ResponseEntity.ok(noteService.notesByStudent(etudiantId, authentication.getName()));
    }

    @GetMapping("/etudiant/{etudiantId}/semestres")
    @PreAuthorize("hasAnyRole('ADMIN', 'ETUDIANT')")
    public ResponseEntity<List<SemestreOptionResponse>> semestersByStudent(@PathVariable Long etudiantId,
                                                                            Authentication authentication) {
        return ResponseEntity.ok(noteService.semestersForStudent(etudiantId, authentication.getName()));
    }

    @GetMapping("/moyennes/etudiant/{etudiantId}/semestre/{semestreId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'ETUDIANT')")
    public ResponseEntity<MoyenneSemestreResponse> semesterAverage(@PathVariable Long etudiantId,
                                                                   @PathVariable Long semestreId,
                                                                   Authentication authentication) {
        return ResponseEntity.ok(noteService.semesterAverage(etudiantId, semestreId, authentication.getName()));
    }
}
