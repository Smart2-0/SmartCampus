package com.smartcampus.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record NoteRequest(
        @NotNull Long etudiantId,
        @NotNull Long moduleId,
        @DecimalMin("0.0") @DecimalMax("20.0") Double noteCC,
        @DecimalMin("0.0") @DecimalMax("20.0") Double noteExamen
) {
    @AssertTrue(message = "Au moins une note (CC ou examen) doit être renseignée")
    public boolean isAtLeastOneGradeProvided() {
        return noteCC != null || noteExamen != null;
    }
}
