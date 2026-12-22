package com.fundoonotes.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class JmsDisabledByDefaultTest {
    @Autowired
    private ApplicationContext context;

    @Test
    void noJmsConsumerOrPublisherIsStartedByDefault() {
        assertTrue(context.getBeansOfType(ArtemisReminderConsumer.class).isEmpty());
        assertTrue(context.getBeansOfType(ArtemisReminderPublisher.class).isEmpty());
    }
}
