package com.smartcampus.dto;

/**
 * Statistiques d'un module dans la deliberation.
 *
 * @param notesCompletes etudiants de la deliberation qui ont une moyenne dans ce module
 * @param moyenneClasse  moyenne arithmetique des moyennes du module, null si aucune
 * @param admis          etudiants dont la moyenne du module est d'au moins 12
 */
public record ModuleDeliberationResponse(
        Long moduleId,
        String code,
        String intitule,
        Double coefficient,
        Integer credits,
        int notesCompletes,
        Double moyenneClasse,
        int admis
) {
}
