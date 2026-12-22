package com.epam.training.gym.workload.api.messaging;

import com.epam.training.gym.common.messaging.WorkloadMessaging;
import com.epam.training.gym.workload.api.dto.WorkloadRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.support.converter.JacksonJsonMessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;

import java.util.Map;

@Configuration
public class JmsConfig {

    @Bean
    public MessageConverter jmsMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName(WorkloadMessaging.TYPE_PROPERTY);
        converter.setTypeIdMappings(Map.of(WorkloadMessaging.TYPE_ID, WorkloadRequest.class));
        return converter;
    }
}
