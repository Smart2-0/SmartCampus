package com.smartcampus.dto;

import java.util.List;

public record HistoriqueAcademiqueResponse(
        Long etudiantId,
        String nomComplet,
        String cne,
        List<SemestreHistoriqueResponse> semestres
) { }
