package com.epam.training.gym.workload.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record MonthlyWorkloadResponse(
        String username,
        int year,
        int month,
        @Schema(description = "Training summary duration of the month, in minutes", example = "105") int duration) {
}
