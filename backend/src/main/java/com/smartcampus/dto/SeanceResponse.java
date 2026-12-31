package com.smartcampus.dto;

import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.TypeSeance;

import java.time.LocalTime;

public record SeanceResponse(
        Long id,
        JourSemaine jour,
        LocalTime heureDebut,
        LocalTime heureFin,
        String salle,
        TypeSeance typeSeance,
        Long moduleId,
        String moduleCode,
        String moduleIntitule,
        Long semestreId,
        String semestreCode,
        String anneeUniversitaire,
        String filiereCode,
        Long enseignantId,
        String enseignantNomComplet
) {
}
