package com.fundoonotes.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fundoonotes.dto.response.NoteResponseDto;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis data access foundation for UC17 caching.
 * Disabled by default: no Redis server is required for local/test execution.
 */
@Component
@ConditionalOnProperty(name = "fundoo.redis.enabled", havingValue = "true")
public class RedisNoteCacheStore implements NoteCacheStore {
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;

    public RedisNoteCacheStore(StringRedisTemplate redis, ObjectMapper mapper,
            @Value("${fundoo.redis.note-ttl:PT10M}") Duration ttl) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("Redis note cache TTL must be positive");
        }
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = ttl;
    }

    private String key(Long userId, Long noteId) {
        if (userId == null || noteId == null || userId <= 0 || noteId <= 0) {
            throw new IllegalArgumentException("User and note IDs must be positive");
        }
        return "fundoo:note:user:" + userId + ":id:" + noteId;
    }

    @Override
    public Optional<NoteResponseDto> get(Long userId, Long noteId) {
        String json = redis.opsForValue().get(key(userId, noteId));
        if (json == null) return Optional.empty();
        try {
            return Optional.of(mapper.readValue(json, NoteResponseDto.class));
        } catch (JsonProcessingException ex) {
            evict(userId, noteId);
            return Optional.empty();
        }
    }

    @Override
    public void put(Long userId, NoteResponseDto note) {
        if (note == null) throw new IllegalArgumentException("Note is required");
        String key = key(userId, note.id());
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(note), ttl);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize note for Redis", ex);
        }
    }

    @Override
    public void evict(Long userId, Long noteId) {
        redis.delete(key(userId, noteId));
    }
}
