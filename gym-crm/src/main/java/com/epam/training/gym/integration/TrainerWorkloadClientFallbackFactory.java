package com.epam.training.gym.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Runs when the call failed or the circuit breaker is open (the microservice is down for some time).
 * The training is already saved and must not fail because of the microservice, so the call is only logged.
 */
@Component
public class TrainerWorkloadClientFallbackFactory implements FallbackFactory<TrainerWorkloadClient> {

    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadClientFallbackFactory.class);

    @Override
    public TrainerWorkloadClient create(Throwable cause) {
        return request -> log.warn("Workload not sent: trainer={}, action={}, reason={}", request.username(),
                request.actionType(), cause.toString());
    }
}
