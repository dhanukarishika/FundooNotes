package com.fundoonotes.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jms.core.JmsTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JmsMessagingTest {
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private ReminderMessage sample() {
        return new ReminderMessage(UUID.randomUUID(), 23L, 91L,
                Instant.parse("2026-12-25T15:00:00Z"));
    }

    @Test
    void publisherSendsJsonToConfiguredQueue() throws Exception {
        JmsTemplate template = mock(JmsTemplate.class);
        ArtemisReminderPublisher publisher =
                new ArtemisReminderPublisher(template, mapper, "fundoo.test.reminders");
        ReminderMessage message = sample();
        publisher.publish(message);
        verify(template).convertAndSend("fundoo.test.reminders", mapper.writeValueAsString(message));
    }

    @Test
    void consumerDeserializesAndDispatchesEvent() throws Exception {
        ReminderMessageHandler handler = mock(ReminderMessageHandler.class);
        ArtemisReminderConsumer consumer = new ArtemisReminderConsumer(mapper, handler);
        ReminderMessage message = sample();
        consumer.receive(mapper.writeValueAsString(message));
        verify(handler).handle(message);
    }

    @Test
    void rejectsInvalidMessageFields() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReminderMessage(null, 1L, 2L, Instant.now()));
        assertThrows(IllegalArgumentException.class,
                () -> new ReminderMessage(UUID.randomUUID(), -1L, 2L, Instant.now()));
        assertThrows(IllegalArgumentException.class,
                () -> new ReminderMessage(UUID.randomUUID(), 1L, 0L, Instant.now()));
    }

    @Test
    void consumerDoesNotHandleMalformedJson() {
        ReminderMessageHandler handler = mock(ReminderMessageHandler.class);
        ArtemisReminderConsumer consumer = new ArtemisReminderConsumer(mapper, handler);
        assertThrows(Exception.class, () -> consumer.receive("invalid-json"));
        verifyNoInteractions(handler);
    }
}
