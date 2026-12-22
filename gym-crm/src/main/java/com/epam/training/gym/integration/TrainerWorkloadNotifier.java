package com.epam.training.gym.integration;

import com.epam.training.gym.common.logging.TransactionIdFilter;
import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.model.Training;
import com.epam.training.gym.model.User;
import com.epam.training.gym.service.event.TrainingWorkloadEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jms.JmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells the trainer-workload microservice about a planned or cancelled training with a message in the queue.
 * Runs after the commit, so the microservice never gets a training that was rolled back.
 */
@Component
public class TrainerWorkloadNotifier {

    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadNotifier.class);

    private final JmsTemplate jmsTemplate;

    public TrainerWorkloadNotifier(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    @TransactionalEventListener
    public void onTrainingWorkload(TrainingWorkloadEvent event) {
        Training training = event.training();
        User trainer = training.getTrainer().getUser();
        WorkloadRequest request = new WorkloadRequest(trainer.getUsername(), trainer.getFirstName(),
                trainer.getLastName(), trainer.isActive(), training.getTrainingDate(), training.getTrainingDuration(),
                event.actionType());
        String transactionId = MDC.get(TransactionIdFilter.MDC_KEY);
        try {
            jmsTemplate.convertAndSend(WorkloadMessaging.QUEUE, request, message -> {
                message.setStringProperty(WorkloadMessaging.TRANSACTION_ID_PROPERTY, transactionId);
                message.setStringProperty(WorkloadMessaging.GROUP_PROPERTY, request.username());
                return message;
            });
            log.info("Workload sent: trainer={}, action={}", request.username(), request.actionType());
        } catch (JmsException e) {
            // The training is already saved and must not fail because of the broker
            log.warn("Workload not sent: trainer={}, action={}, reason={}", request.username(),
                    request.actionType(), e.toString());
        }
    }
}
