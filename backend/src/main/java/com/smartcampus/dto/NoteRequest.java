package com.smartcampus.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/**
 * Saisie d'une note (SMAR-16 / US-11). Une note peut etre saisie en deux temps (CC puis examen) :
 * la moyenne et le statut ne sont calcules que lorsque les deux notes sont presentes.
 */
public record NoteRequest(
        @NotNull(message = "L'étudiant est obligatoire")
        Long etudiantId,

        @NotNull(message = "Le module est obligatoire")
        Long moduleId,

        @DecimalMin(value = "0.0", message = "La note de CC doit être comprise entre 0 et 20")
        @DecimalMax(value = "20.0", message = "La note de CC doit être comprise entre 0 et 20")
        @Digits(integer = 2, fraction = 2, message = "La note de CC accepte au plus 2 décimales")
        Double noteCC,

        @DecimalMin(value = "0.0", message = "La note d'examen doit être comprise entre 0 et 20")
        @DecimalMax(value = "20.0", message = "La note d'examen doit être comprise entre 0 et 20")
        @Digits(integer = 2, fraction = 2, message = "La note d'examen accepte au plus 2 décimales")
        Double noteExamen
) {

    @AssertTrue(message = "Saisissez au moins une note (CC ou examen)")
    public boolean isAuMoinsUneNote() {
        return noteCC != null || noteExamen != null;
    }
}
