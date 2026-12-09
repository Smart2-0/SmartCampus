package com.smartcampus.dto;

/**
 * Module affecte a un enseignant, avec son contexte (semestre, filiere).
 */
public record ModuleAffecteResponse(
        Long id,
        String code,
        String intitule,
        Long semestreId,
        String semestreCode,
        Long filiereId,
        String filiereCode
) {
}
