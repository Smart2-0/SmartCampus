package com.smartcampus.dto;

import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.TypeSeance;

import java.time.LocalTime;
import java.util.List;

public record ConfigurationPlanningResponse(
        List<JourSemaine> jours,
        List<CreneauResponse> creneaux,
        List<String> salles,
        List<TypeSeance> typesSeance
) {
    public record CreneauResponse(LocalTime debut, LocalTime fin) {
    }
}
