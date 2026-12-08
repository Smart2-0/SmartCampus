package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

public record ModuleDashboardStat(Long moduleId, String code, String intitule,
        Double moyenne, Long nombreEtudiants, StatutDeliberation statut) { }
