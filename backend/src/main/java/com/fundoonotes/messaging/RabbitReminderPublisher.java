package com.fundoonotes.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * RabbitMQ alternative to the JMS/Artemis reminder publisher.
 * No broker connection occurs until publishing is enabled and invoked.
 */
@Service
@ConditionalOnProperty(name = "fundoo.rabbitmq.enabled", havingValue = "true")
public class RabbitReminderPublisher {
    private final RabbitTemplate template;
    private final ObjectMapper mapper;
    private final String exchange;
    private final String routingKey;

    public RabbitReminderPublisher(RabbitTemplate template, ObjectMapper mapper,
            @Value("${fundoo.rabbitmq.exchange}") String exchange,
            @Value("${fundoo.rabbitmq.routing-key}") String routingKey) {
        this.template = template;
        this.mapper = mapper;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    public void publish(ReminderMessage reminder) {
        try {
            String payload = mapper.writeValueAsString(reminder);
            template.convertAndSend(exchange, routingKey, payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize reminder event", ex);
        }
    }
}
