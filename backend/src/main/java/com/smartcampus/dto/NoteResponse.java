package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.time.LocalDateTime;

public record NoteResponse(
        Long id,
        Long etudiantId,
        String etudiantNomComplet,
        Long moduleId,
        String moduleCode,
        String moduleIntitule,
        Double noteCC,
        Double noteExamen,
        Double moyenneModule,
        StatutDeliberation statutDeliberation,
        LocalDateTime dateSaisie
) { }
