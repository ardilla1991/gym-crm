package com.epam.training.gym.workload.api.messaging;

import com.epam.training.gym.common.logging.TransactionIdFilter;
import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.api.mapper.WorkloadMapper;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Receives the trainings sent by Gym CRM. A message without required information goes to the dead letter queue.
 * An exception returns the message to the broker, which delivers it again.
 */
@Component
public class WorkloadListener {

    private static final Logger log = LoggerFactory.getLogger(WorkloadListener.class);

    private final TrainerWorkloadService service;
    private final Validator validator;
    private final JmsTemplate jmsTemplate;

    public WorkloadListener(TrainerWorkloadService service, Validator validator, JmsTemplate jmsTemplate) {
        this.service = service;
        this.validator = validator;
        this.jmsTemplate = jmsTemplate;
    }

    @JmsListener(destination = WorkloadMessaging.QUEUE)
    public void onWorkload(@Payload WorkloadRequest request,
                           @Header(name = WorkloadMessaging.TRANSACTION_ID_PROPERTY, required = false)
                           String transactionId) {
        if (transactionId != null) {
            MDC.put(TransactionIdFilter.MDC_KEY, transactionId);
        }
        try {
            String errors = validate(request);
            if (errors.isEmpty()) {
                service.update(WorkloadMapper.toModel(request));
            } else {
                sendToDeadLetterQueue(request, transactionId, errors);
            }
        } finally {
            MDC.remove(TransactionIdFilter.MDC_KEY);
        }
    }

    private String validate(WorkloadRequest request) {
        return validator.validate(request).stream()
                .map(error -> error.getPropertyPath() + ": " + error.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
    }

    private void sendToDeadLetterQueue(WorkloadRequest request, String transactionId, String errors) {
        jmsTemplate.convertAndSend(WorkloadMessaging.DEAD_LETTER_QUEUE, request, message -> {
            message.setStringProperty(WorkloadMessaging.TRANSACTION_ID_PROPERTY, transactionId);
            message.setStringProperty(WorkloadMessaging.ERROR_PROPERTY, errors);
            return message;
        });
        log.warn("Workload message moved to {}: {}", WorkloadMessaging.DEAD_LETTER_QUEUE, errors);
    }
}
