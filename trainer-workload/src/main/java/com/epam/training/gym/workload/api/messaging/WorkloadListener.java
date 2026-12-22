package com.epam.training.gym.workload.api.messaging;

import com.epam.training.gym.common.logging.TransactionIdFilter;
import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import com.epam.training.gym.workload.api.mapper.WorkloadMapper;
import com.epam.training.gym.workload.service.TrainerWorkloadService;
import com.epam.training.gym.workload.service.exception.InvalidInputException;
import jakarta.validation.Validator;
import org.slf4j.MDC;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** Receives the trainings sent by Gym CRM. An exception returns the message to the broker, which delivers it again. */
@Component
public class WorkloadListener {

    private final TrainerWorkloadService service;
    private final Validator validator;

    public WorkloadListener(TrainerWorkloadService service, Validator validator) {
        this.service = service;
        this.validator = validator;
    }

    @JmsListener(destination = WorkloadMessaging.QUEUE)
    public void onWorkload(@Payload WorkloadRequest request,
                           @Header(name = WorkloadMessaging.TRANSACTION_ID_PROPERTY, required = false)
                           String transactionId) {
        if (transactionId != null) {
            MDC.put(TransactionIdFilter.MDC_KEY, transactionId);
        }
        try {
            validate(request);
            service.update(WorkloadMapper.toModel(request));
        } finally {
            MDC.remove(TransactionIdFilter.MDC_KEY);
        }
    }

    private void validate(WorkloadRequest request) {
        String errors = validator.validate(request).stream()
                .map(error -> error.getPropertyPath() + ": " + error.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        if (!errors.isEmpty()) {
            throw new InvalidInputException(errors);
        }
    }
}
