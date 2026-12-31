package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.time.LocalDateTime;

/**
 * Note d'un etudiant dans un module (contrat d'API, section 8).
 *
 * @param moyenneModule      CC x 40 % + examen x 60 %, null tant qu'une des deux notes manque
 * @param statutDeliberation statut du module, null tant que la moyenne n'est pas calculee
 * @param saisiePar          nom complet de l'auteur de la derniere saisie
 */
public record NoteResponse(
        Long id,
        Long etudiantId,
        String etudiantNom,
        String etudiantCne,
        Long moduleId,
        String moduleCode,
        String moduleIntitule,
        Double noteCC,
        Double noteExamen,
        Double moyenneModule,
        StatutDeliberation statutDeliberation,
        LocalDateTime dateSaisie,
        String saisiePar
) {
}
