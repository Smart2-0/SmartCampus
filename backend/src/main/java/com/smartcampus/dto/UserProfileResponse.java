package com.smartcampus.dto;

import com.smartcampus.entity.Role;

/**
 * Profil utilisateur sans donnée d'authentification sensible.
 */
public record UserProfileResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        Role role,
        Boolean actif,
        boolean roleModifiable
) {
}
