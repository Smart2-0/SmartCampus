package com.smartcampus.dto;

/** Avancement de la saisie des notes d'un module de l'enseignant. */
public record AvancementModuleResponse(
        Long moduleId,
        String code,
        String intitule,
        String semestreCode,
        String filiereCode,
        long etudiantsInscrits,
        long notesCompletes,
        Double moyenne
) {
}
