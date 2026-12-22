package com.fundoonotes.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;

/**
 * JMS listeners only start with an explicitly configured broker.
 * The local/test profiles keep messaging disabled by default.
 */
@Configuration
@EnableJms
@ConditionalOnProperty(name = "fundoo.jms.enabled", havingValue = "true")
public class JmsConfiguration {
}
