package com.smartcampus.dto;

import java.time.LocalTime;

public record SeanceResponse(Long id, String jour, LocalTime heureDebut, LocalTime heureFin,
                             String salle, String typeSeance, String moduleCode, String moduleIntitule,
                             Long enseignantId, String enseignantNom, String enseignantPrenom,
                             Long semestreId, String semestreCode) {
}
