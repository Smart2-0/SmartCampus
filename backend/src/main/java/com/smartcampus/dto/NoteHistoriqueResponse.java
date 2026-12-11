package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

/**
 * Resultat d'un module dans l'historique academique. Les champs de note sont null si le module n'est pas encore note.
 */
public record NoteHistoriqueResponse(
        Long moduleId,
        String moduleCode,
        String moduleIntitule,
        Double coefficient,
        Integer credits,
        Double noteCC,
        Double noteExamen,
        Double moyenneModule,
        StatutDeliberation statut
) {
}
