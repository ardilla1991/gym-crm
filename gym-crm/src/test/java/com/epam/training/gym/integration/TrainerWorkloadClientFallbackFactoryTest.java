package com.epam.training.gym.integration;

import com.epam.training.gym.model.ActionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class TrainerWorkloadClientFallbackFactoryTest {

    @Test
    void create_failedCall_doesNotThrow() {
        TrainerWorkloadClient fallback = new TrainerWorkloadClientFallbackFactory()
                .create(new IllegalStateException("Connection refused"));

        assertDoesNotThrow(() -> fallback.updateWorkload(new WorkloadRequest("Anna.Lee", "Anna", "Lee", true,
                LocalDate.of(2026, 12, 3), 60, ActionType.ADD)));
    }
}
