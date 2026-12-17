package com.smartcampus.dto;

import java.time.LocalDate;

public record EtudiantResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String cne,
        LocalDate dateNaissance,
        String statutAcademique,
        Boolean actif,
        Long filiereId,
        String filiereIntitule
) {
}
