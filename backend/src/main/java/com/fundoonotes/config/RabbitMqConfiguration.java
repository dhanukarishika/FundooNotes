package com.fundoonotes.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declare durable queue topology only when a RabbitMQ broker is configured.
 * Disabled by default for local development and automated tests.
 */
@Configuration
@EnableRabbit
@ConditionalOnProperty(name = "fundoo.rabbitmq.enabled", havingValue = "true")
public class RabbitMqConfiguration {
    @Bean
    public DirectExchange reminderExchange(
            @Value("${fundoo.rabbitmq.exchange}") String exchange) {
        return new DirectExchange(exchange, true, false);
    }

    @Bean
    public Queue rabbitReminderQueue(@Value("${fundoo.rabbitmq.queue}") String queue) {
        return new Queue(queue, true);
    }

    @Bean
    public Binding reminderQueueBinding(Queue rabbitReminderQueue,
            DirectExchange reminderExchange,
            @Value("${fundoo.rabbitmq.routing-key}") String routingKey) {
        return BindingBuilder.bind(rabbitReminderQueue).to(reminderExchange).with(routingKey);
    }
}
