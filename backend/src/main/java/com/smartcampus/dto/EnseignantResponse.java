package com.smartcampus.dto;

import java.util.List;

public record EnseignantResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        Boolean actif,
        List<ModuleOptionResponse> modules
) { }
