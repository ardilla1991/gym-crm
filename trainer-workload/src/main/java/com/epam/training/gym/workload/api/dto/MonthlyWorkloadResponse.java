package com.epam.training.gym.workload.api.dto;

/**
 * @param duration training summary duration of the month, in minutes
 */
public record MonthlyWorkloadResponse(String username, int year, int month, int duration) {
}
