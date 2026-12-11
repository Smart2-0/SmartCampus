package com.smartcampus.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * Salles et creneaux predefinis de la planification (SMAR-14 / US-09).
 * Format des creneaux : {@code HH:mm-HH:mm} separes par des virgules, dans l'ordre de la journee.
 */
@Component
public class ConfigurationPlanning {

    private final List<String> salles;
    private final List<Creneau> creneaux;

    public ConfigurationPlanning(
            @Value("${smartcampus.planning.salles:A101,A102,B201,Amphi 1}") String salles,
            @Value("${smartcampus.planning.creneaux:08:30-10:30,10:45-12:45,14:00-16:00,16:15-18:15}")
            String creneaux
    ) {
        this.salles = Arrays.stream(salles.split(","))
                .map(String::trim)
                .filter(salle -> !salle.isEmpty())
                .distinct()
                .toList();
        this.creneaux = Arrays.stream(creneaux.split(","))
                .map(String::trim)
                .filter(creneau -> !creneau.isEmpty())
                .map(ConfigurationPlanning::lireCreneau)
                .toList();
        if (this.salles.isEmpty() || this.creneaux.isEmpty()) {
            throw new IllegalStateException("La planification exige au moins une salle et un creneau");
        }
    }

    public List<String> salles() {
        return salles;
    }

    public List<Creneau> creneaux() {
        return creneaux;
    }

    private static Creneau lireCreneau(String valeur) {
        String[] bornes = valeur.split("-");
        try {
            if (bornes.length == 2) {
                Creneau creneau = new Creneau(LocalTime.parse(bornes[0].trim()), LocalTime.parse(bornes[1].trim()));
                if (creneau.debut().isBefore(creneau.fin())) {
                    return creneau;
                }
            }
        } catch (DateTimeParseException ignored) {
            // message explicite ci-dessous
        }
        throw new IllegalStateException("Creneau de planification invalide : '" + valeur + "' (attendu HH:mm-HH:mm)");
    }

    public record Creneau(LocalTime debut, LocalTime fin) {
    }
}
