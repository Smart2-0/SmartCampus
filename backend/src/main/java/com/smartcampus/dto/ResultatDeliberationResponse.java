package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.util.List;

/**
 * Ligne du proces-verbal de deliberation : un etudiant et ses resultats sur le semestre.
 *
 * @param complet            true si tous les modules du semestre ont une moyenne
 * @param modulesNotes       nombre de modules qui ont une moyenne
 * @param moyenneSemestre    moyenne ponderee par les coefficients, null tant que le semestre est incomplet
 * @param statutDeliberation decision du semestre, null tant que le semestre est incomplet
 * @param rang               rang parmi les etudiants au semestre complet (ex aequo au meme rang), null sinon
 * @param notes              une ligne par module, dans l'ordre des modules de la deliberation
 */
public record ResultatDeliberationResponse(
        Long etudiantId,
        String cne,
        String nomComplet,
        boolean actif,
        boolean complet,
        int modulesNotes,
        Double moyenneSemestre,
        StatutDeliberation statutDeliberation,
        Integer rang,
        List<NoteHistoriqueResponse> notes
) {
}
