package com.fundoonotes.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RabbitMessagingTest {
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private ReminderMessage event() {
        return new ReminderMessage(UUID.randomUUID(), 11L, 19L,
                Instant.parse("2026-12-30T13:30:00Z"));
    }

    @Test
    void publishesJsonToExchangeUsingRoutingKey() throws Exception {
        RabbitTemplate template = mock(RabbitTemplate.class);
        RabbitReminderPublisher publisher = new RabbitReminderPublisher(
                template, mapper, "fundoo.exchange", "reminder.notify");
        ReminderMessage msg = event();
        publisher.publish(msg);
        verify(template).convertAndSend("fundoo.exchange", "reminder.notify",
                mapper.writeValueAsString(msg));
    }

    @Test
    void consumerDispatchesDeserializedEvent() throws Exception {
        ReminderMessageHandler handler = mock(ReminderMessageHandler.class);
        RabbitReminderConsumer consumer = new RabbitReminderConsumer(mapper, handler);
        ReminderMessage msg = event();
        consumer.receive(mapper.writeValueAsString(msg));
        verify(handler).handle(msg);
    }

    @Test
    void consumerRejectsMalformedPayload() {
        ReminderMessageHandler handler = mock(ReminderMessageHandler.class);
        RabbitReminderConsumer consumer = new RabbitReminderConsumer(mapper, handler);
        assertThrows(Exception.class, () -> consumer.receive("not-json"));
        verifyNoInteractions(handler);
    }

    @Test
    void messagesDoNotIncludePersonalDetails() throws Exception {
        String json = mapper.writeValueAsString(event());
        assertFalse(json.contains("password"));
        assertFalse(json.contains("email"));
        assertTrue(json.contains("noteId"));
    }
}
