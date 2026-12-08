package com.smartcampus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Requete de creation ou mise a jour d'un semestre.
 */
public record SemestreRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Size(max = 30, message = "Le code ne doit pas depasser 30 caracteres")
        String code,

        @NotBlank(message = "L'annee universitaire est obligatoire")
        @Size(max = 30, message = "L'annee universitaire ne doit pas depasser 30 caracteres")
        String anneeUniversitaire,

        @NotNull(message = "La filiere est obligatoire")
        Long filiereId
) {
}

