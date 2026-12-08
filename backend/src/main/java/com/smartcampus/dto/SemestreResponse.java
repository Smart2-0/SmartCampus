package com.smartcampus.dto;

/**
 * Reponse API representant un semestre et sa filiere associee.
 */
public record SemestreResponse(
        Long id,
        String code,
        String anneeUniversitaire,
        Long filiereId,
        String filiereCode,
        String filiereIntitule
) {
}

