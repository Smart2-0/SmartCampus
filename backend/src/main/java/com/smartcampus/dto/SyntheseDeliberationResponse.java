package com.smartcampus.dto;

/**
 * Synthese de la deliberation d'un semestre.
 *
 * @param tauxReussite    pourcentage d'admis parmi les etudiants au semestre complet (1 decimale), null si aucun
 * @param moyenneGenerale moyenne des moyennes de semestre des etudiants au semestre complet, null si aucun
 */
public record SyntheseDeliberationResponse(
        int effectif,
        int complets,
        int incomplets,
        int admis,
        int rattrapage,
        int ajournes,
        Double tauxReussite,
        Double moyenneGenerale,
        Double meilleureMoyenne,
        Double plusBasseMoyenne
) {
}
