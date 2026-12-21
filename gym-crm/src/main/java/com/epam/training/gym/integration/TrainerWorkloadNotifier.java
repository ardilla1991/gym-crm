package com.epam.training.gym.integration;

import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.User;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells the trainer-workload microservice about a planned or cancelled training.
 * Runs after the commit, so the microservice never gets a training that was rolled back.
 * A failed call is handled by {@link TrainerWorkloadClientFallbackFactory}.
 */
@Component
public class TrainerWorkloadNotifier {

    private final TrainerWorkloadClient workloadClient;

    public TrainerWorkloadNotifier(TrainerWorkloadClient workloadClient) {
        this.workloadClient = workloadClient;
    }

    @TransactionalEventListener
    public void onTrainingWorkload(TrainingWorkloadEvent event) {
        Training training = event.training();
        User trainer = training.getTrainer().getUser();
        workloadClient.updateWorkload(new WorkloadRequest(trainer.getUsername(), trainer.getFirstName(),
                trainer.getLastName(), trainer.isActive(), training.getTrainingDate(), training.getTrainingDuration(),
                event.actionType()));
    }
}
