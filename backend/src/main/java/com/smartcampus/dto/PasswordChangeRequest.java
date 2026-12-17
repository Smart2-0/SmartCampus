package com.smartcampus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @NotBlank String ancienMotDePasse,
        @NotBlank @Size(min = 8, max = 100) String nouveauMotDePasse
) {
}
