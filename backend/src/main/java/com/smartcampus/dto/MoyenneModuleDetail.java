package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

public record MoyenneModuleDetail(
        Long moduleId,
        String moduleCode,
        String moduleIntitule,
        Double coefficient,
        Integer credits,
        Double noteCC,
        Double noteExamen,
        Double moyenneModule,
        StatutDeliberation statutDeliberation
) { }
