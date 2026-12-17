package com.smartcampus.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Creation d'un profil enseignant et de son compte. {@code moduleIds} (facultatif) affecte les modules
 * dans la meme transaction.
 */
public record EnseignantCreateRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 100) String motDePasse,
        @NotBlank @Size(max = 30) String matricule,
        @NotBlank @Size(max = 150) String specialite,
        @NotBlank @Size(max = 100) String grade,
        List<@NotNull Long> moduleIds
) {
}
