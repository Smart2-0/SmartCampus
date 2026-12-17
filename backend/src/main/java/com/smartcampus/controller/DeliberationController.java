package com.smartcampus.controller;

import com.smartcampus.dto.DeliberationResponse;
import com.smartcampus.service.DeliberationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Deliberation d'un semestre (SMAR-17 / US-12), reservee a l'Admin.
 */
@RestController
@RequestMapping("/api/deliberations")
public class DeliberationController {

    private final DeliberationService deliberationService;

    public DeliberationController(DeliberationService deliberationService) {
        this.deliberationService = deliberationService;
    }

    @GetMapping("/semestre/{semestreId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DeliberationResponse> deliberation(@PathVariable Long semestreId) {
        return ResponseEntity.ok(deliberationService.deliberation(semestreId));
    }
}
