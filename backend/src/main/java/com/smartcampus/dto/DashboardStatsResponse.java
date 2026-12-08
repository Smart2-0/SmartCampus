package com.smartcampus.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.smartcampus.entity.StatutDeliberation;
import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardStatsResponse(
        String role,
        Long nombreEtudiants,
        Long nombreEnseignants,
        Long nombreFilieres,
        Double tauxReussiteGlobal,
        Double moyenneGenerale,
        List<FiliereDashboardStat> statsParFiliere,
        Long nombreModulesEnseignes,
        Long nombreEtudiantsSuivis,
        Double moyenneModulesEnseignes,
        Double tauxReussiteModulesEnseignes,
        List<ModuleDashboardStat> statsParModule,
        String semestreCode,
        Double moyenneSemestreCourant,
        StatutDeliberation statutSemestreCourant,
        Long nombreModulesValides,
        Long nombreModulesTotal,
        Double progressionSemestre,
        Instant genereLe
) { }
