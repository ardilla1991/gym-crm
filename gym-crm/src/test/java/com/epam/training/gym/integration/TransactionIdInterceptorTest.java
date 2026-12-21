package com.epam.training.gym.integration;

import com.epam.training.gym.common.logging.TransactionIdFilter;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TransactionIdInterceptorTest {

    private final TransactionIdInterceptor interceptor = new TransactionIdInterceptor();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void apply_requestWithTransactionId_passesItOn() {
        MDC.put(TransactionIdFilter.MDC_KEY, "tx-42");
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertEquals(List.of("tx-42"), List.copyOf(template.headers().get(TransactionIdFilter.HEADER)));
    }

    @Test
    void apply_noTransactionId_addsNoHeader() {
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertFalse(template.headers().containsKey(TransactionIdFilter.HEADER));
    }
}
