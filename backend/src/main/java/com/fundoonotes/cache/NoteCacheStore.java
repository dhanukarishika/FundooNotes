package com.fundoonotes.cache;

import com.fundoonotes.dto.response.NoteResponseDto;
import java.util.Optional;

/**
 * Cache abstraction. All keys are scoped to user and note to prevent
 * accidental cross-user cache access.
 */
public interface NoteCacheStore {
    Optional<NoteResponseDto> get(Long userId, Long noteId);
    void put(Long userId, NoteResponseDto note);
    void evict(Long userId, Long noteId);
}
