package com.smartcampus.dto;

import java.util.List;

/**
 * Bilan d'une generation : seances creees ou supprimees, modules non planifies avec leur raison,
 * et emploi du temps complet du semestre apres generation.
 */
public record GenerationEmploiDuTempsResponse(
        Long semestreId,
        String semestreCode,
        int seancesCreees,
        int seancesSupprimees,
        List<ModuleNonPlanifie> modulesNonPlanifies,
        List<SeanceResponse> seances
) {
}
