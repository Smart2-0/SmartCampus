package com.smartcampus.controller;

import com.smartcampus.dto.EnseignantCreateRequest;
import com.smartcampus.dto.EnseignantRequest;
import com.smartcampus.dto.EnseignantResponse;
import com.smartcampus.dto.ModuleAssignmentRequest;
import com.smartcampus.service.EnseignantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

import java.util.List;

@RestController
@RequestMapping("/api/enseignants")
@PreAuthorize("hasRole('ADMIN')")
public class EnseignantController {
    private final EnseignantService service;

    public EnseignantController(EnseignantService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<List<EnseignantResponse>> list() { return ResponseEntity.ok(service.list()); }

    @GetMapping("/{id}")
    public ResponseEntity<EnseignantResponse> get(@PathVariable Long id) { return ResponseEntity.ok(service.get(id)); }

    @PostMapping
    public ResponseEntity<EnseignantResponse> create(@Valid @RequestBody EnseignantCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EnseignantResponse> update(@PathVariable Long id,
                                                      @Valid @RequestBody EnseignantRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @PutMapping("/{id}/modules")
    public ResponseEntity<EnseignantResponse> assignModules(@PathVariable Long id,
            @Valid @RequestBody ModuleAssignmentRequest request) {
        return ResponseEntity.ok(service.assignModules(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
