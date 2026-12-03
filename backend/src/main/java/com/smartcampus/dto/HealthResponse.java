package com.smartcampus.dto;

import java.time.Instant;

/**
 * Reponse standard de l'endpoint de sante GET /api/health.
 */
public record HealthResponse(
        String status,
        String service,
        String database,
        Instant timestamp
) {
}
