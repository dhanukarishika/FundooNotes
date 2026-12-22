package com.fundoonotes.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Times must be supplied as ISO-8601 UTC instants or include an offset. */
public record NoteReminderRequestDto(
        @NotNull(message = "Reminder time is required")
        @Future(message = "Reminder time must be in the future")
        Instant reminderAt
) {
}
