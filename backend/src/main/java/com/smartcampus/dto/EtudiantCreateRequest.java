package com.smartcampus.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EtudiantCreateRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 100) String motDePasse,
        @NotBlank @Size(max = 30) String cne,
        @NotNull @Past LocalDate dateNaissance,
        @NotBlank @Size(max = 40) String statutAcademique,
        Long filiereId
) {
}
