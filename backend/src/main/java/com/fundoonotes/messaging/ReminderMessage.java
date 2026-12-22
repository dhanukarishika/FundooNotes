package com.fundoonotes.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * An event describing a reminder ready for asynchronous processing.
 * No user email, passwords, or note content is included.
 */
public record ReminderMessage(UUID eventId, Long userId, Long noteId, Instant reminderAt) {
    public ReminderMessage {
        if (eventId == null || userId == null || noteId == null || reminderAt == null
                || userId <= 0 || noteId <= 0) {
            throw new IllegalArgumentException("Reminder message fields must be valid");
        }
    }
}
