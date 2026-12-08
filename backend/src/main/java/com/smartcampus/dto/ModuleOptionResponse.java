package com.smartcampus.dto;

public record ModuleOptionResponse(
        Long id,
        String code,
        String intitule,
        Double coefficient,
        Integer credits,
        Long semestreId,
        String semestreCode,
        Long filiereId,
        String filiereIntitule
) { }
