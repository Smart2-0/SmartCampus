package com.smartcampus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Requete de creation ou mise a jour d'un semestre.
 */
public record SemestreRequest(
        @NotBlank(message = "Le code est obligatoire")
        @Size(max = 30, message = "Le code ne doit pas depasser 30 caracteres")
        @Pattern(regexp = "^\\s*[Ss]\\d{1,2}\\s*$", message = "Le code doit etre de la forme S1, S2... S10")
        String code,

        @NotBlank(message = "L'annee universitaire est obligatoire")
        @Pattern(regexp = "^\\s*\\d{4}-\\d{4}\\s*$", message = "Format attendu : AAAA-AAAA (ex. 2026-2027)")
        @Size(max = 30, message = "L'annee universitaire ne doit pas depasser 30 caracteres")
        String anneeUniversitaire,

        @NotNull(message = "La filiere est obligatoire")
        Long filiereId
) {
}

