package com.fundoonotes.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fundoo.jms.enabled", havingValue = "true")
public class ArtemisReminderConsumer {
    private final ObjectMapper mapper;
    private final ReminderMessageHandler handler;

    public ArtemisReminderConsumer(ObjectMapper mapper, ReminderMessageHandler handler) {
        this.mapper = mapper;
        this.handler = handler;
    }

    @JmsListener(destination = "${fundoo.jms.reminders-queue:fundoo.reminder.notifications}")
    public void receive(String payload) throws Exception {
        ReminderMessage message = mapper.readValue(payload, ReminderMessage.class);
        handler.handle(message);
    }
}
