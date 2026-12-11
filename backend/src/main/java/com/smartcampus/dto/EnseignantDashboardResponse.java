package com.smartcampus.dto;

import java.util.List;

/**
 * Tableau de bord de l'enseignant (SMAR-19 / US-14).
 *
 * @param etudiantsConcernes etudiants actifs des filieres de ses modules
 * @param notesAttendues     une note par etudiant inscrit et par module
 * @param avancementSaisie   notes completes / notes attendues, en pourcentage
 * @param moyenneModules     moyenne des notes de ses modules, null si aucune
 */
public record EnseignantDashboardResponse(
        String profil,
        int totalModules,
        long etudiantsConcernes,
        long notesCompletes,
        long notesAttendues,
        Double avancementSaisie,
        Double moyenneModules,
        List<AvancementModuleResponse> modules
) {
}
