package com.epam.training.gym.integration;

import com.epam.training.gym.common.logging.TransactionIdFilter;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/** Passes the transactionId of the current request to the microservice, so the logs of both services match. */
@Component
public class TransactionIdInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        String transactionId = MDC.get(TransactionIdFilter.MDC_KEY);
        if (transactionId != null) {
            template.header(TransactionIdFilter.HEADER, transactionId);
        }
    }
}
