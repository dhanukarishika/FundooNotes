package com.fundoonotes.cloud;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CloudResilienceServiceTest {
    @Autowired CloudResilienceService resilience;
    @Autowired RemoteDependencyStatusClient client;

    @Test
    void successfulExternalCallReturnsItsResult() {
        assertEquals("AVAILABLE", resilience.checkDependency(() -> "AVAILABLE"));
    }

    @Test
    void failedExternalCallUsesSafeFallback() {
        assertEquals("UNAVAILABLE",
                resilience.checkDependency(() -> { throw new IllegalStateException("private detail"); }));
    }

    @Test
    void fallbackDoesNotRevealFailureMessage() {
        String fallback = resilience.checkDependency(() -> {
            throw new IllegalArgumentException("secret user information");
        });
        assertEquals("UNAVAILABLE", fallback);
        assertFalse(fallback.contains("secret"));
    }

    @Test
    void supplierIsInvokedOnlyOnceForSuccessfulCall() {
        AtomicInteger calls = new AtomicInteger();
        String value = resilience.checkDependency(() -> {
            calls.incrementAndGet();
            return "OK";
        });
        assertEquals("OK", value);
        assertEquals(1, calls.get());
    }

    @Test
    void rejectsNullRemoteCall() {
        assertThrows(NullPointerException.class, () -> resilience.checkDependency(null));
    }

    @Test
    void noDependencyIsContactedWithoutConfiguration() {
        assertEquals("NOT_CONFIGURED", client.status());
    }
}
