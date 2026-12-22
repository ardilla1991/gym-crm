package com.epam.training.gym.workload.api.controller.api;

import com.epam.training.gym.workload.api.ApiDocumentation;
import com.epam.training.gym.workload.api.dto.MonthlyWorkloadResponse;
import com.epam.training.gym.workload.api.exception.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Workloads", description = "Monthly training minutes of a trainer")
@SecurityRequirement(name = ApiDocumentation.BEARER_AUTH)
public interface WorkloadApiDocs {

    @Operation(summary = "Training minutes of a trainer in a month",
            description = "0 if the trainer has no trainings in this month.")
    @ApiResponse(responseCode = "200", description = "The duration of the month")
    @ApiResponse(responseCode = "400", description = "Month is not 1-12, or a value has a wrong format",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Missing, invalid or expired token")
    @ApiResponse(responseCode = "404", description = "The trainer has no summary",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    MonthlyWorkloadResponse getMonthly(String username, int year, int month);
}
