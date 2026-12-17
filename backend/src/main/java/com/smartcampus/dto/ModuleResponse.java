package com.smartcampus.dto;

/**
 * Reponse API representant un module et son contexte (semestre, filiere).
 */
public record ModuleResponse(
        Long id,
        String code,
        String intitule,
        Double coefficient,
        Integer credits,
        Long semestreId,
        String semestreCode,
        Long filiereId,
        String filiereCode,
        Long enseignantId,
        String enseignantNomComplet
) {
}

