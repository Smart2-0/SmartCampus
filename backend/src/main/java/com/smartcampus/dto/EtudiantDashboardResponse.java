package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.util.List;

/**
 * Tableau de bord de l'etudiant (SMAR-19 / US-14), issu de son historique academique.
 *
 * @param dernierSemestre    dernier semestre complet (« S7 2026-2027 »), null si aucun
 * @param modulesEnAttente   modules de ses semestres sans moyenne
 * @param seancesParSemaine  seances de son emploi du temps (semestre planifie le plus recent)
 * @param moyennesModules    modules qui ont une moyenne, dans l'ordre chronologique
 */
public record EtudiantDashboardResponse(
        String profil,
        String filiere,
        String dernierSemestre,
        Double derniereMoyenne,
        StatutDeliberation derniereDecision,
        int modulesNotes,
        int modulesValides,
        int modulesEnAttente,
        int seancesParSemaine,
        List<MoyenneModuleResponse> moyennesModules
) {
}
