package com.epam.training.gym.service.event;

import com.epam.training.gym.model.ActionType;
import com.epam.training.gym.model.Training;

/** The trainer's workload changed. Listeners get it only after the transaction is committed. */
public record TrainingWorkloadEvent(Training training, ActionType actionType) {
}
