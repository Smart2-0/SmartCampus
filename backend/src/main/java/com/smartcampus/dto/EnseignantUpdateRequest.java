package com.smartcampus.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Modification d'un profil enseignant. {@code moduleIds} null laisse les affectations inchangees ;
 * une liste (meme vide) remplace les affectations dans la meme transaction.
 */
public record EnseignantUpdateRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 30) String matricule,
        @NotBlank @Size(max = 150) String specialite,
        @NotBlank @Size(max = 100) String grade,
        List<@NotNull Long> moduleIds
) {
}
