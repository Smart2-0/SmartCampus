package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

/** Moyenne d'un module de l'etudiant (graphique du tableau de bord). */
public record MoyenneModuleResponse(
        String code,
        String intitule,
        String semestreCode,
        Double moyenne,
        StatutDeliberation statut
) {
}
