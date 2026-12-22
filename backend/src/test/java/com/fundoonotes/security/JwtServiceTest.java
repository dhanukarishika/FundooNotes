package com.fundoonotes.security;

import io.jsonwebtoken.ExpiredJwtException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String KEY = Base64.getEncoder().encodeToString(
            "AnExampleOnlySecretForTestsWithAtLeast32Bytes!"
                    .getBytes(StandardCharsets.UTF_8));
    private static final Instant START = Instant.parse("2026-12-22T05:00:00Z");

    private JwtService service(Instant now) {
        return new JwtService(KEY, Duration.ofMinutes(15), Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void generatesAndValidatesSignedToken() {
        JwtService jwt = service(START);
        String token = jwt.generateToken(42L);
        assertEquals(3, token.split("\\.").length);
        assertTrue(jwt.isValid(token));
        assertEquals(42L, jwt.extractUserId(token));
    }

    @Test
    void rejectsExpiredToken() {
        String token = service(START).generateToken(12L);
        JwtService later = service(START.plus(Duration.ofMinutes(16)));
        assertFalse(later.isValid(token));
        assertThrows(ExpiredJwtException.class, () -> later.extractUserId(token));
    }

    @Test
    void rejectsTamperedSignature() {
        JwtService jwt = service(START);
        String token = jwt.generateToken(99L);
        String[] parts = token.split("\\.");
        String signature = parts[2];
        String tampered = parts[0] + "." + parts[1] + "." +
                (signature.charAt(0) == 'A' ? "B" : "A") + signature.substring(1);
        assertFalse(jwt.isValid(tampered));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        String token = service(START).generateToken(8L);
        String otherKey = Base64.getEncoder().encodeToString(
                "AnotherTotallyDifferentTestSecretOf32Bytes!"
                    .getBytes(StandardCharsets.UTF_8));
        JwtService other = new JwtService(otherKey, Duration.ofMinutes(15),
                Clock.fixed(START, ZoneOffset.UTC));
        assertFalse(other.isValid(token));
    }

    @Test
    void rejectsWeakAndMissingSecrets() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService("", Duration.ofMinutes(10), Clock.systemUTC()));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService(Base64.getEncoder().encodeToString("short".getBytes()),
                        Duration.ofMinutes(10), Clock.systemUTC()));
    }

    @Test
    void rejectsInvalidUserIdsAndLifetime() {
        JwtService jwt = service(START);
        assertThrows(IllegalArgumentException.class, () -> jwt.generateToken(null));
        assertThrows(IllegalArgumentException.class, () -> jwt.generateToken(0L));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtService(KEY, Duration.ZERO, Clock.systemUTC()));
        assertFalse(jwt.isValid("bad.token"));
        assertFalse(jwt.isValid(null));
    }
}
