package com.epam.training.gym.common.logging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

import java.util.List;

/**
 * Registers the logging filters in every service that has gym-common.
 * Settings: gym.logging.path-prefix (default /api/v1), gym.logging.omitted-body-routes and
 * gym.logging.masked-fields (both default to none).
 */
@AutoConfiguration
public class LoggingConfig {

    /** Before requestLoggingFilter and before Spring Security: the transactionId must be set before the request is logged. */
    @Bean
    public FilterRegistrationBean<TransactionIdFilter> transactionIdFilter() {
        FilterRegistrationBean<TransactionIdFilter> registration = new FilterRegistrationBean<>(new TransactionIdFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RequestLoggingFilter> requestLoggingFilter(
            @Value("${gym.logging.path-prefix:/api/v1}") String pathPrefix,
            @Value("${gym.logging.omitted-body-routes:}") List<String> omittedBodyRoutes,
            @Value("${gym.logging.masked-fields:}") List<String> maskedFields) {
        FilterRegistrationBean<RequestLoggingFilter> registration =
                new FilterRegistrationBean<>(new RequestLoggingFilter(pathPrefix, omittedBodyRoutes, maskedFields));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 2);
        return registration;
    }
}
