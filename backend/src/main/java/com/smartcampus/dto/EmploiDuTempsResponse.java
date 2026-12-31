package com.smartcampus.dto;

import java.util.List;

/**
 * Emploi du temps hebdomadaire d'un profil (SMAR-15 / US-10).
 *
 * @param semestres semestres planifies du profil, du plus recent au plus ancien
 * @param semestreId semestre affiche ({@code null} = tous les semestres de l'enseignant)
 */
public record EmploiDuTempsResponse(
        List<SemestreOptionResponse> semestres,
        Long semestreId,
        List<SeanceResponse> seances
) {
}
