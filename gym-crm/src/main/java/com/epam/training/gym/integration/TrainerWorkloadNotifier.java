package com.epam.training.gym.integration;

import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.User;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells the trainer-workload microservice about a planned or cancelled training.
 * Runs after the commit, so the microservice never gets a training that was rolled back.
 * A failed call is only logged: the training is already saved and must not fail because of the microservice.
 */
@Component
public class TrainerWorkloadNotifier {

    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadNotifier.class);

    private final TrainerWorkloadClient workloadClient;

    public TrainerWorkloadNotifier(TrainerWorkloadClient workloadClient) {
        this.workloadClient = workloadClient;
    }

    @TransactionalEventListener
    public void onTrainingWorkload(TrainingWorkloadEvent event) {
        Training training = event.training();
        User trainer = training.getTrainer().getUser();
        WorkloadRequest request = new WorkloadRequest(trainer.getUsername(), trainer.getFirstName(),
                trainer.getLastName(), trainer.isActive(), training.getTrainingDate(), training.getTrainingDuration(),
                event.actionType());
        try {
            workloadClient.updateWorkload(request);
            log.info("Workload sent: trainer={}, action={}", trainer.getUsername(), event.actionType());
        } catch (FeignException e) {
            log.warn("Workload not sent: trainer={}, action={}, reason={}", trainer.getUsername(),
                    event.actionType(), e.getMessage());
        }
    }
}
