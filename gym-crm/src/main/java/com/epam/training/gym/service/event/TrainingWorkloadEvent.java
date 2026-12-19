package com.epam.training.gym.service.event;

import com.epam.training.gym.model.ActionType;
import com.epam.training.gym.model.Training;

public record TrainingWorkloadEvent(Training training, ActionType actionType) {
}
