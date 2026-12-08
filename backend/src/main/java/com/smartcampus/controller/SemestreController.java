package com.smartcampus.controller;

import com.smartcampus.dto.SemestreRequest;
import com.smartcampus.dto.SemestreResponse;
import com.smartcampus.service.SemestreService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints REST de gestion des semestres rattaches aux filieres.
 */
@RestController
@RequestMapping("/api/semestres")
public class SemestreController {

    private final SemestreService semestreService;

    public SemestreController(SemestreService semestreService) {
        this.semestreService = semestreService;
    }

    @GetMapping
    public ResponseEntity<List<SemestreResponse>> findAll(@RequestParam(required = false) Long filiereId) {
        return ResponseEntity.ok(semestreService.findAll(filiereId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SemestreResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(semestreService.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SemestreResponse> create(@Valid @RequestBody SemestreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(semestreService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SemestreResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody SemestreRequest request
    ) {
        return ResponseEntity.ok(semestreService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        semestreService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
