package com.epam.training.gym.integration;

import com.epam.training.gym.model.ActionType;

import java.time.LocalDate;

/**
 * Body of the call to the trainer-workload microservice.
 *
 * @param trainingDuration duration in minutes
 */
public record WorkloadRequest(String username, String firstName, String lastName, boolean isActive,
                              LocalDate trainingDate, int trainingDuration, ActionType actionType) {
}
