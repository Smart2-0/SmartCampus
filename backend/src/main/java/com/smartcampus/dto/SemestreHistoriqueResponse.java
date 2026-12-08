package com.smartcampus.dto;

import java.util.List;

public record SemestreHistoriqueResponse(
        Long semestreId,
        String code,
        String anneeUniversitaire,
        Double moyenne,
        String statut,
        List<NoteResponse> notes
) { }
