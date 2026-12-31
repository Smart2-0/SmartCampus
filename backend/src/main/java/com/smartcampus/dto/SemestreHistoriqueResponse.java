package com.smartcampus.dto;

import com.smartcampus.entity.StatutDeliberation;

import java.util.List;

/**
 * Bilan d'un semestre dans l'historique academique.
 *
 * @param filiere            filiere du semestre ("CODE - Intitule") : un etudiant peut avoir change de filiere
 * @param complet            true si tous les modules du semestre ont une moyenne
 * @param moyenneSemestre    moyenne ponderee par les coefficients, null tant que le semestre est incomplet
 * @param statutDeliberation statut du semestre, null tant que le semestre est incomplet
 * @param notes              une ligne par module du semestre, notee ou non
 */
public record SemestreHistoriqueResponse(
        Long semestreId,
        String semestreCode,
        String anneeUniversitaire,
        String filiere,
        boolean complet,
        Double moyenneSemestre,
        StatutDeliberation statutDeliberation,
        List<NoteHistoriqueResponse> notes
) {
}
