package com.fundoonotes.config;

import com.fundoonotes.security.JwtService;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JWT is deliberately disabled until the secure login flow is introduced.
 * When enabled, the application fails fast if the signing key is missing or weak.
 */
@Configuration
public class JwtConfiguration {
    @Bean
    @ConditionalOnProperty(name = "fundoo.jwt.enabled", havingValue = "true")
    public JwtService jwtService(
            @Value("${fundoo.jwt.secret-base64:}") String base64Secret,
            @Value("${fundoo.jwt.expiration-ms:86400000}") long expirationMillis) {
        return new JwtService(base64Secret, Duration.ofMillis(expirationMillis), Clock.systemUTC());
    }
}
