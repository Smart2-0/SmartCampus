package com.smartcampus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Requete de creation ou mise a jour d'un module.
 * {@code enseignantId} est facultatif : null signifie "aucun enseignant responsable".
 */
public record ModuleRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Size(max = 30, message = "Le code ne doit pas depasser 30 caracteres")
        String code,

        @NotBlank(message = "L'intitule est obligatoire")
        @Size(max = 150, message = "L'intitule ne doit pas depasser 150 caracteres")
        String intitule,

        @NotNull(message = "Le coefficient est obligatoire")
        @Positive(message = "Le coefficient doit etre strictement positif")
        Double coefficient,

        @NotNull(message = "Les credits sont obligatoires")
        @Positive(message = "Les credits doivent etre strictement positifs")
        Integer credits,

        @NotNull(message = "Le semestre est obligatoire")
        Long semestreId,

        Long enseignantId
) {
}

