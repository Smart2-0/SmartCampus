package com.smartcampus.controller;

import com.smartcampus.dto.EnseignantCreateRequest;
import com.smartcampus.dto.EnseignantResponse;
import com.smartcampus.dto.EnseignantUpdateRequest;
import com.smartcampus.dto.ModuleAffecteResponse;
import com.smartcampus.dto.ModuleAssignmentRequest;
import com.smartcampus.service.EnseignantService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Endpoints REST des profils enseignants et de leurs affectations (contrat d'API, section 5).
 */
@RestController
@RequestMapping("/api/enseignants")
public class EnseignantController {

    private static final String ADMIN_OU_SOI_MEME =
            "hasRole('ADMIN') or (hasRole('ENSEIGNANT') and @enseignantService.isOwner(#p0, authentication.name))";

    private final EnseignantService enseignantService;

    public EnseignantController(EnseignantService enseignantService) {
        this.enseignantService = enseignantService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<EnseignantResponse>> list() {
        return ResponseEntity.ok(enseignantService.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize(ADMIN_OU_SOI_MEME)
    public ResponseEntity<EnseignantResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(enseignantService.get(id));
    }

    @GetMapping("/{id}/modules")
    @PreAuthorize(ADMIN_OU_SOI_MEME)
    public ResponseEntity<List<ModuleAffecteResponse>> modules(@PathVariable Long id) {
        return ResponseEntity.ok(enseignantService.modules(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EnseignantResponse> create(@Valid @RequestBody EnseignantCreateRequest request) {
        EnseignantResponse created = enseignantService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EnseignantResponse> update(@PathVariable Long id,
                                                     @Valid @RequestBody EnseignantUpdateRequest request) {
        return ResponseEntity.ok(enseignantService.update(id, request));
    }

    @PutMapping("/{id}/modules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EnseignantResponse> assignModules(@PathVariable Long id,
                                                            @Valid @RequestBody ModuleAssignmentRequest request) {
        return ResponseEntity.ok(enseignantService.affecterModules(id, request.moduleIds()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        enseignantService.desactiver(id);
        return ResponseEntity.noContent().build();
    }
}
