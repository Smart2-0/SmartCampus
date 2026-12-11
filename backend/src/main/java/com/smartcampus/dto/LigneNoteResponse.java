package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.time.LocalDateTime;

/**
 * Ligne de la feuille de notes d'un module : un etudiant et sa note (champs de note null si pas encore saisie).
 *
 * @param modifiable        false pour un etudiant desactive ou qui n'est plus inscrit dans la filiere du module
 * @param motifLectureSeule raison affichee quand la ligne n'est pas modifiable
 */
public record LigneNoteResponse(
        Long etudiantId,
        String cne,
        String nomComplet,
        boolean modifiable,
        String motifLectureSeule,
        Long noteId,
        Double noteCC,
        Double noteExamen,
        Double moyenneModule,
        StatutDeliberation statutDeliberation,
        LocalDateTime dateSaisie,
        String saisiePar
) {
}
