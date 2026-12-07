package com.smartcampus.dto;

import com.smartcampus.entity.Role;

/**
 * Profil de l'utilisateur authentifie.
 */
public record UserProfileResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        Role role,
        Boolean actif
) {
}
