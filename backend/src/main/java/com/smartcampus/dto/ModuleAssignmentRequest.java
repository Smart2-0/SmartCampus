package com.smartcampus.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Remplace la liste des modules affectes a un enseignant.
 */
public record ModuleAssignmentRequest(@NotNull List<@NotNull Long> moduleIds) {
}
