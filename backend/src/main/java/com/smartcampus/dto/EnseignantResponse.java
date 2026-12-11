package com.smartcampus.dto;

import java.util.List;

public record EnseignantResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String matricule,
        String specialite,
        String grade,
        Boolean actif,
        List<ModuleAffecteResponse> modules
) {
}
