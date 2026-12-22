package com.fundoonotes.messaging;

import com.fundoonotes.config.RabbitMqConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class RabbitDisabledByDefaultTest {
    @Autowired
    private ApplicationContext context;

    @Test
    void rabbitPublisherConsumerAndTopologyDisabledWithoutBroker() {
        assertTrue(context.getBeansOfType(RabbitReminderPublisher.class).isEmpty());
        assertTrue(context.getBeansOfType(RabbitReminderConsumer.class).isEmpty());
        assertTrue(context.getBeansOfType(RabbitMqConfiguration.class).isEmpty());
    }
}
