package com.smartcampus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record SeanceRequest(
        @NotBlank @Size(max = 15) String jour,
        @NotNull LocalTime heureDebut,
        @NotNull LocalTime heureFin,
        @NotBlank @Size(max = 40) String salle,
        @NotBlank @Size(max = 30) String typeSeance,
        @NotNull Long moduleId,
        @NotNull Long enseignantId
) { }
