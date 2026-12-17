package com.smartcampus.dto;

/** Nombre d'etudiants actifs d'une filiere (tableau de bord Admin). */
public record EffectifFiliereResponse(String filiere, Long effectif) {
}
