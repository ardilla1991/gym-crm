package com.epam.training.gym.workload.api.dto;

import com.epam.training.gym.workload.model.ActionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record WorkloadRequest(
        @NotBlank @Schema(example = "Jessica.Wilson") String username,
        @NotBlank @Schema(example = "Jessica") String firstName,
        @NotBlank @Schema(example = "Wilson") String lastName,
        @NotNull @Schema(description = "Whether the trainer is active", example = "true") Boolean isActive,
        @NotNull @Schema(description = "Date of the training", example = "2026-12-10") LocalDate trainingDate,
        @NotNull @Positive @Schema(description = "Duration in minutes", example = "60") Integer trainingDuration,
        @NotNull ActionType actionType) {
}
