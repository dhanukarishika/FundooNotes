package com.fundoonotes.cache;

import com.fundoonotes.dto.response.NoteResponseDto;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** No external cache connections when Redis is not enabled. */
@Component
@ConditionalOnProperty(name = "fundoo.redis.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpNoteCacheStore implements NoteCacheStore {
    @Override
    public Optional<NoteResponseDto> get(Long userId, Long noteId) {
        return Optional.empty();
    }

    @Override
    public void put(Long userId, NoteResponseDto note) {
        // Intentionally does not cache.
    }

    @Override
    public void evict(Long userId, Long noteId) {
        // Intentionally does not cache.
    }
}
