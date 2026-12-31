package com.smartcampus.dto;

/**
 * Module proposé dans l'ecran de saisie des notes, avec l'avancement de la saisie.
 *
 * @param etudiantsInscrits etudiants actifs de la filiere du module
 * @param notesCompletes    etudiants inscrits qui ont deja leurs deux notes (CC et examen)
 */
public record ModuleSaisieResponse(
        Long id,
        String code,
        String intitule,
        Double coefficient,
        Long semestreId,
        String semestreCode,
        String anneeUniversitaire,
        String filiereCode,
        String enseignantNomComplet,
        long etudiantsInscrits,
        long notesCompletes
) {
}
