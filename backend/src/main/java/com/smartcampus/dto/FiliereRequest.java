package com.smartcampus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Requete de creation ou mise a jour d'une filiere.
 */
public record FiliereRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Size(max = 30, message = "Le code ne doit pas depasser 30 caracteres")
        String code,

        @NotBlank(message = "L'intitule est obligatoire")
        @Size(max = 150, message = "L'intitule ne doit pas depasser 150 caracteres")
        String intitule,

        @Size(max = 500, message = "La description ne doit pas depasser 500 caracteres")
        String description
) {
}

