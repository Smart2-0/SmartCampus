package com.smartcampus.controller;

import com.smartcampus.dto.SeanceRequest;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.service.PlanificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
@PreAuthorize("hasRole('ADMIN')")
public class PlanificationController {
    private final PlanificationService service;

    public PlanificationController(PlanificationService service) { this.service = service; }

    @PostMapping("/api/emplois-du-temps/generer/{semestreId}")
    public ResponseEntity<List<SeanceResponse>> generate(@PathVariable Long semestreId) {
        return ResponseEntity.ok(service.generate(semestreId));
    }

    @PostMapping("/api/seances")
    public ResponseEntity<SeanceResponse> create(@Valid @RequestBody SeanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/api/seances/{id}")
    public ResponseEntity<SeanceResponse> replace(@PathVariable Long id,
            @Valid @RequestBody SeanceRequest request) {
        return ResponseEntity.ok(service.replace(id, request));
    }

    @DeleteMapping("/api/seances/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
