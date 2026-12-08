package com.smartcampus.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ModuleAssignmentRequest(@NotNull List<@NotNull Long> moduleIds) { }
