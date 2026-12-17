package com.smartcampus.dto;

import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.TypeSeance;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

/**
 * Ajout ou modification manuelle d'une seance. {@code enseignantId} est facultatif : s'il est fourni,
 * il doit designer l'enseignant affecte au module (l'enseignant d'une seance est celui du module).
 */
public record SeanceRequest(
        @NotNull JourSemaine jour,
        @NotNull LocalTime heureDebut,
        @NotNull LocalTime heureFin,
        @NotBlank @Size(max = 40) String salle,
        @NotNull TypeSeance typeSeance,
        @NotNull Long moduleId,
        Long enseignantId
) {
}
