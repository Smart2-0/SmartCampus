package com.smartcampus.dto;

import com.smartcampus.entity.Role;

/**
 * Reponse renvoyee apres une authentification JWT reussie.
 */
public record AuthResponse(
        String token,
        String type,
        Long id,
        String nom,
        String prenom,
        String email,
        Role role
) {
}
