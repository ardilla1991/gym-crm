package com.epam.training.gym.workload.api.messaging;

import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.model.ActionType;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkloadListenerTest {

    private static ValidatorFactory validatorFactory;

    private TrainerWorkloadService service;
    private JmsTemplate jmsTemplate;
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
        jmsTemplate = Mockito.mock(JmsTemplate.class);
        listener = new WorkloadListener(service, validatorFactory.getValidator(), jmsTemplate);
    }

    @Test
    void onWorkload_validMessage_updatesWorkload() {
        listener.onWorkload(request("John.Smith", 60), "tx-1");

        verify(service).update(any());
        verifyNoInteractions(jmsTemplate);
    }

    @Test
    void onWorkload_missingFields_movesMessageToDeadLetterQueue() throws JMSException {
        listener.onWorkload(request(null, null), "tx-1");

        ArgumentCaptor<MessagePostProcessor> postProcessor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(jmsTemplate).convertAndSend(eq(WorkloadMessaging.DEAD_LETTER_QUEUE), eq((Object) request(null, null)),
                postProcessor.capture());
        Message message = mock(Message.class);
        postProcessor.getValue().postProcessMessage(message);
        verify(message).setStringProperty(WorkloadMessaging.ERROR_PROPERTY,
                "trainingDuration: must not be null; username: must not be blank");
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
