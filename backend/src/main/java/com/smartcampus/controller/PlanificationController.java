package com.smartcampus.controller;

import com.smartcampus.dto.ConfigurationPlanningResponse;
import com.smartcampus.dto.GenerationEmploiDuTempsResponse;
import com.smartcampus.dto.SeanceRequest;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.service.PlanificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * SMAR-14 (US-09) : gestion des seances et generation automatique de l'emploi du temps
 * (contrat d'API, section 7).
 */
@RestController
public class PlanificationController {

    private final PlanificationService planificationService;

    public PlanificationController(PlanificationService planificationService) {
        this.planificationService = planificationService;
    }

    @GetMapping("/api/emplois-du-temps/configuration")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ConfigurationPlanningResponse> configuration() {
        return ResponseEntity.ok(planificationService.configuration());
    }

    @PostMapping("/api/emplois-du-temps/generer/{semestreId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GenerationEmploiDuTempsResponse> generer(
            @PathVariable Long semestreId,
            @RequestParam(defaultValue = "false") boolean remplacer
    ) {
        return ResponseEntity.ok(planificationService.generer(semestreId, remplacer));
    }

    @GetMapping("/api/emplois-du-temps/semestre/{semestreId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENSEIGNANT', 'ETUDIANT')")
    public ResponseEntity<List<SeanceResponse>> semestre(@PathVariable Long semestreId) {
        return ResponseEntity.ok(planificationService.seancesDuSemestre(semestreId));
    }

    @PostMapping("/api/seances")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SeanceResponse> creer(@Valid @RequestBody SeanceRequest request) {
        SeanceResponse seance = planificationService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(seance.id())
                .toUri();
        return ResponseEntity.created(location).body(seance);
    }

    @PutMapping("/api/seances/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SeanceResponse> modifier(@PathVariable Long id, @Valid @RequestBody SeanceRequest request) {
        return ResponseEntity.ok(planificationService.modifier(id, request));
    }

    @DeleteMapping("/api/seances/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        planificationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
