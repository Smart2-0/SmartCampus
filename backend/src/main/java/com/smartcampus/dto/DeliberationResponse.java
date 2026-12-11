package com.smartcampus.dto;

import java.util.List;

/**
 * Deliberation d'un semestre (SMAR-17 / US-12) : synthese, statistiques par module et proces-verbal.
 */
public record DeliberationResponse(
        Long semestreId,
        String semestreCode,
        String anneeUniversitaire,
        String filiere,
        double totalCoefficients,
        SyntheseDeliberationResponse synthese,
        List<ModuleDeliberationResponse> modules,
        List<ResultatDeliberationResponse> resultats
) {
}
