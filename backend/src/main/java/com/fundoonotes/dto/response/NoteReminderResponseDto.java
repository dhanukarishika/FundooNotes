package com.fundoonotes.dto.response;

import java.time.Instant;

public record NoteReminderResponseDto(
        Long noteId,
        String title,
        Instant reminderAt
) {
}
