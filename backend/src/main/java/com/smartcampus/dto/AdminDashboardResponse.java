package com.smartcampus.dto;

import java.util.List;

/**
 * Tableau de bord de l'Admin (SMAR-19 / US-14, contrat d'API section 9). Indicateurs calcules en base.
 *
 * @param totalEtudiants  etudiants actifs
 * @param totalEnseignants enseignants actifs
 * @param notesCompletes  notes de module qui ont une moyenne (CC et examen saisis)
 * @param tauxReussite    pourcentage de ces notes de module avec une moyenne d'au moins 12, null si aucune
 * @param moyenneGenerale moyenne de ces notes de module, null si aucune
 */
public record AdminDashboardResponse(
        String profil,
        long totalEtudiants,
        long totalEnseignants,
        long totalFilieres,
        long totalModules,
        long notesCompletes,
        Double tauxReussite,
        Double moyenneGenerale,
        List<EffectifFiliereResponse> etudiantsParFiliere
) {
}
