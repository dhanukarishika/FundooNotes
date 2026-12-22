package com.fundoonotes.cloud;

import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

/**
 * Circuit breaker boundary for optional external integrations.
 * Any dependency failure produces a non-sensitive fallback.
 */
@Service
public class CloudResilienceService {
    private final CircuitBreakerFactory<?, ?> breakers;

    public CloudResilienceService(CircuitBreakerFactory<?, ?> breakers) {
        this.breakers = breakers;
    }

    public String checkDependency(Supplier<String> remoteCall) {
        Objects.requireNonNull(remoteCall, "remoteCall must not be null");
        return breakers.create("fundooExternalDependency")
                .run(remoteCall, exception -> "UNAVAILABLE");
    }
}
