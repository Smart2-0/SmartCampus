package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.util.List;

public record MoyenneSemestreResponse(
        Long etudiantId,
        String etudiantNomComplet,
        Long semestreId,
        String semestreCode,
        Double moyenneSemestre,
        StatutDeliberation statutDeliberation,
        List<MoyenneModuleDetail> modules
) { }
