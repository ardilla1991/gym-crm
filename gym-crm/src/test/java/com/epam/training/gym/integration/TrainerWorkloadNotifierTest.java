package com.epam.training.gym.integration;

import com.epam.training.gym.common.logging.TransactionIdFilter;
import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.model.ActionType;
import com.epam.training.gym.model.Trainer;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.User;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.jms.UncategorizedJmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadNotifierTest {

    @Mock
    private JmsTemplate jmsTemplate;

    @InjectMocks
    private TrainerWorkloadNotifier notifier;

    @AfterEach
    void clearLogContext() {
        MDC.clear();
    }

    @Test
    void onTrainingWorkload_sendsTrainerAndTrainingToQueue() throws JMSException {
        MDC.put(TransactionIdFilter.MDC_KEY, "tx-1");

        notifier.onTrainingWorkload(event());

        ArgumentCaptor<MessagePostProcessor> postProcessor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(jmsTemplate).convertAndSend(eq(WorkloadMessaging.QUEUE), eq((Object) new WorkloadRequest("Anna.Lee",
                "Anna", "Lee", true, LocalDate.of(2026, 12, 3), 60, ActionType.DELETE)), postProcessor.capture());
        Message message = mock(Message.class);
        postProcessor.getValue().postProcessMessage(message);
        verify(message).setStringProperty(WorkloadMessaging.TRANSACTION_ID_PROPERTY, "tx-1");
        verify(message).setStringProperty(WorkloadMessaging.GROUP_PROPERTY, "Anna.Lee");
    }

    @Test
    void onTrainingWorkload_brokerUnavailable_doesNotFail() {
        doThrow(new UncategorizedJmsException("broker is down"))
                .when(jmsTemplate).convertAndSend(anyString(), any(Object.class), any(MessagePostProcessor.class));

        assertDoesNotThrow(() -> notifier.onTrainingWorkload(event()));
    }

    private static TrainingWorkloadEvent event() {
        User user = User.builder().username("Anna.Lee").firstName("Anna").lastName("Lee").isActive(true).build();
        Training training = Training.builder()
                .trainer(Trainer.builder().user(user).build())
                .trainingDate(LocalDate.of(2026, 12, 3))
                .trainingDuration(60)
                .build();
        return new TrainingWorkloadEvent(training, ActionType.DELETE);
    }
}
