package com.smartcampus.dto;

/**
 * Reponse API representant une filiere.
 */
public record FiliereResponse(
        Long id,
        String code,
        String intitule,
        String description
) {
}

