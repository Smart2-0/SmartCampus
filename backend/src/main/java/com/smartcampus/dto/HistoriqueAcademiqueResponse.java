package com.smartcampus.dto;

import java.util.List;

/**
 * Historique academique consolide d'un etudiant (contrat d'API, section 4).
 *
 * @param filiere filiere actuelle au format "CODE - Intitule", null si l'etudiant n'est pas affecte
 */
public record HistoriqueAcademiqueResponse(
        Long etudiantId,
        String nomComplet,
        String cne,
        String filiere,
        Boolean actif,
        List<SemestreHistoriqueResponse> semestres
) {
}
