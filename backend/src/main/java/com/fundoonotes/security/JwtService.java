package com.fundoonotes.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;
import javax.crypto.SecretKey;

/**
 * Generates and verifies signed HS256 access tokens.
 * Does not authenticate a user or authorize access to any endpoint;
 * Spring Security integration is a separate use case.
 */
public final class JwtService {
    private final SecretKey signingKey;
    private final Duration lifetime;
    private final Clock clock;

    public JwtService(String base64Key, Duration lifetime, Clock clock) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalArgumentException("A Base64-encoded signing key is required");
        }
        Objects.requireNonNull(lifetime, "lifetime is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
        if (lifetime.isZero() || lifetime.isNegative()) {
            throw new IllegalArgumentException("JWT expiration must be positive");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(base64Key);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("JWT signing key must be valid Base64", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT HS256 signing key must contain at least 32 bytes");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.lifetime = lifetime;
    }

    public String generateToken(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("A positive user ID is required");
        }
        Instant issuedAt = clock.instant();
        return Jwts.builder()
                .subject(userId.toString())
                .issuer("fundoo-notes")
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plus(lifetime)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Long extractUserId(String token) {
        Claims claims = parseClaims(token);
        String subject = claims.getSubject();
        try {
            long userId = Long.parseLong(subject);
            if (userId <= 0) throw new IllegalArgumentException("User ID must be positive");
            return userId;
        } catch (NumberFormatException | NullPointerException ex) {
            throw new IllegalArgumentException("JWT has no valid user ID", ex);
        }
    }

    public boolean isValid(String token) {
        try {
            extractUserId(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("JWT must not be blank");
        }
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer("fundoo-notes")
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
