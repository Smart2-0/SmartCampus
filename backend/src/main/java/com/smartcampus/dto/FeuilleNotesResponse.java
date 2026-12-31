package com.smartcampus.dto;

import java.util.List;

/**
 * Feuille de notes d'un module : les etudiants actifs de sa filiere, plus ceux qui y ont deja une note.
 */
public record FeuilleNotesResponse(
        ModuleSaisieResponse module,
        List<LigneNoteResponse> lignes
) {
}
