package com.epam.training.gym.workload.api.messaging;

import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.model.ActionType;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import com.epam.training.gym.workload.service.exception.InvalidInputException;
import jakarta.jms.JMSException;
import jakarta.jms.TextMessage;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkloadListenerTest {

    private static ValidatorFactory validatorFactory;

    private TrainerWorkloadService service;
    private WorkloadListener listener;

    @BeforeAll
    static void createValidatorFactory() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {
        service = Mockito.mock(TrainerWorkloadService.class);
        listener = new WorkloadListener(service, validatorFactory.getValidator());
    }

    @Test
    void onWorkload_validMessage_updatesWorkload() {
        listener.onWorkload(request("John.Smith", 60), "tx-1");

        verify(service).update(any());
    }

    @Test
    void onWorkload_missingFields_throwsAndDoesNotUpdate() {
        InvalidInputException e = assertThrows(InvalidInputException.class,
                () -> listener.onWorkload(request(null, null), null));

        assertEquals("trainingDuration: must not be null; username: must not be blank", e.getMessage());
        verify(service, never()).update(any());
    }

    @Test
    void converter_readsMessageOfGymCrm() throws JMSException {
        TextMessage message = mock(TextMessage.class);
        when(message.getStringProperty(WorkloadMessaging.TYPE_PROPERTY)).thenReturn(WorkloadMessaging.TYPE_ID);
        when(message.getText()).thenReturn("""
                {"username":"John.Smith","firstName":"John","lastName":"Smith","isActive":true,
                 "trainingDate":"2026-12-03","trainingDuration":60,"actionType":"ADD"}""");

        Object request = new JmsConfig().jmsMessageConverter().fromMessage(message);

        assertEquals(request("John.Smith", 60), request);
    }

    private static WorkloadRequest request(String username, Integer duration) {
        return new WorkloadRequest(username, "John", "Smith", true, LocalDate.of(2026, 12, 3), duration,
                ActionType.ADD);
    }
}
