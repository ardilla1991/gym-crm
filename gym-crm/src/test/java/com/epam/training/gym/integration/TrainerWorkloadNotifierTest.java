package com.epam.training.gym.integration;

import com.epam.training.gym.model.ActionType;
import com.epam.training.gym.model.Trainer;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.User;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadNotifierTest {

    @Mock
    private TrainerWorkloadClient workloadClient;

    @InjectMocks
    private TrainerWorkloadNotifier notifier;

    private TrainingWorkloadEvent event;

    @BeforeEach
    void setUp() {
        User user = User.builder().username("Anna.Lee").firstName("Anna").lastName("Lee").isActive(true).build();
        Training training = Training.builder()
                .trainer(Trainer.builder().user(user).build())
                .trainingDate(LocalDate.of(2026, 12, 3))
                .trainingDuration(60)
                .build();
        event = new TrainingWorkloadEvent(training, ActionType.ADD);
    }

    @Test
    void onTrainingWorkload_sendsTrainerAndTrainingToMicroservice() {
        notifier.onTrainingWorkload(event);

        verify(workloadClient).updateWorkload(new WorkloadRequest("Anna.Lee", "Anna", "Lee", true,
                LocalDate.of(2026, 12, 3), 60, ActionType.ADD));
    }

    @Test
    void onTrainingWorkload_microserviceFails_doesNotThrow() {
        doThrow(mock(FeignException.class)).when(workloadClient).updateWorkload(any());

        assertDoesNotThrow(() -> notifier.onTrainingWorkload(event));
    }
}
