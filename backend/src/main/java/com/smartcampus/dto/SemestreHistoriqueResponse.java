package com.smartcampus.dto;

import java.util.List;

public record SemestreHistoriqueResponse(
        Long semestreId,
        String code,
        String anneeUniversitaire,
        String filiereCode,
        String filiereIntitule,
        Double moyenne,
        String statut,
        List<NoteResponse> notes
) { }
