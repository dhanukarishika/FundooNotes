package com.fundoonotes.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fundoonotes.dto.response.NoteResponseDto;
import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RedisNoteCacheStoreTest {
    private final StringRedisTemplate template = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final Duration ttl = Duration.ofMinutes(10);
    private RedisNoteCacheStore cache;

    @BeforeEach
    void setup() {
        when(template.opsForValue()).thenReturn(values);
        cache = new RedisNoteCacheStore(template, mapper, ttl);
    }

    private NoteResponseDto note() {
        return new NoteResponseDto(19L, "Reminder", "Body", false, false, false,
                LocalDateTime.parse("2026-12-22T10:00:00"),
                LocalDateTime.parse("2026-12-22T10:30:00"));
    }

    @Test
    void writesJsonWithUserScopedKeyAndTtl() throws Exception {
        NoteResponseDto n = note();
        cache.put(4L, n);
        verify(values).set("fundoo:note:user:4:id:19", mapper.writeValueAsString(n), ttl);
    }

    @Test
    void loadsCachedNote() throws Exception {
        NoteResponseDto n = note();
        when(values.get("fundoo:note:user:4:id:19")).thenReturn(mapper.writeValueAsString(n));
        assertEquals(n, cache.get(4L, 19L).orElseThrow());
    }

    @Test
    void missingKeyIsCacheMiss() {
        assertTrue(cache.get(4L, 19L).isEmpty());
    }

    @Test
    void corruptJsonIsEvictedAndMissed() {
        when(values.get("fundoo:note:user:4:id:19")).thenReturn("broken-json");
        assertTrue(cache.get(4L, 19L).isEmpty());
        verify(template).delete("fundoo:note:user:4:id:19");
    }

    @Test
    void invalidIdsAndTtlAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> cache.get(0L, 1L));
        assertThrows(IllegalArgumentException.class, () -> cache.evict(1L, -1L));
        assertThrows(IllegalArgumentException.class,
                () -> new RedisNoteCacheStore(template, mapper, Duration.ZERO));
    }
}
