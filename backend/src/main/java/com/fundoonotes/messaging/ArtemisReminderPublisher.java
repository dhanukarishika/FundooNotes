package com.fundoonotes.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "fundoo.jms.enabled", havingValue = "true")
public class ArtemisReminderPublisher implements ReminderPublisher {
    private final JmsTemplate template;
    private final ObjectMapper mapper;
    private final String queueName;

    public ArtemisReminderPublisher(JmsTemplate template, ObjectMapper mapper,
            @Value("${fundoo.jms.reminders-queue:fundoo.reminder.notifications}") String queueName) {
        this.template = template;
        this.mapper = mapper;
        this.queueName = queueName;
    }

    @Override
    public void publish(ReminderMessage message) {
        try {
            template.convertAndSend(queueName, mapper.writeValueAsString(message));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize reminder message", exception);
        }
    }
}
