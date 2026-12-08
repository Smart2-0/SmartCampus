package com.smartcampus.dto;

public record FiliereDashboardStat(Long filiereId, String code, String intitule,
        Long nombreEtudiants, Double moyenneGenerale, Double tauxReussite) { }
