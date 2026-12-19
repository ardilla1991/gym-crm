package com.epam.training.gym.workload.model;

import java.time.LocalDate;

public record WorkloadChange(String username, String firstName, String lastName, boolean active,
                             LocalDate trainingDate, int trainingDuration, ActionType actionType) {
}
