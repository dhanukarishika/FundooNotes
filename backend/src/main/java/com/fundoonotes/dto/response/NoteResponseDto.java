package com.fundoonotes.dto.response;

import java.time.LocalDateTime;

public record NoteResponseDto(
        Long id,
        String title,
        String description,
        boolean pinned,
        boolean archived,
        boolean trashed,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
