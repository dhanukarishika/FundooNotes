package com.fundoonotes.batch;

/** Non-sensitive audit information about a note. */
public record NoteAuditRow(Long noteId, boolean pinned, boolean archived,
                           boolean trashed, boolean hasReminder) {
}
