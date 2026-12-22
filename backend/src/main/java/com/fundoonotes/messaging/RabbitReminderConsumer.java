package com.fundoonotes.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fundoo.rabbitmq.enabled", havingValue = "true")
public class RabbitReminderConsumer {
    private final ObjectMapper mapper;
    private final ReminderMessageHandler handler;

    public RabbitReminderConsumer(ObjectMapper mapper, ReminderMessageHandler handler) {
        this.mapper = mapper;
        this.handler = handler;
    }

    @RabbitListener(queues = "${fundoo.rabbitmq.queue}")
    public void receive(String payload) throws Exception {
        ReminderMessage message = mapper.readValue(payload, ReminderMessage.class);
        handler.handle(message);
    }
}
