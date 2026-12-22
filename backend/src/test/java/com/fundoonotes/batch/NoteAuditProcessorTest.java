package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NoteAuditProcessorTest {
    private final NoteAuditProcessor processor = new NoteAuditProcessor();

    @Test
    void activeNoteHasNoArchiveTrashOrReminderFlags() throws Exception {
        Note note = new Note();
        note.setId(12L);
        note.setTitle("Private content");
        NoteAuditRow result = processor.process(note);
        assertEquals(12L, result.noteId());
        assertFalse(result.archived());
        assertFalse(result.trashed());
        assertFalse(result.hasReminder());
    }

    @Test
    void archivedPinnedAndReminderFlagsAreConverted() throws Exception {
        Note note = new Note();
        note.setId(9L);
        note.setArchived(true);
        note.setPinned(true);
        note.setReminderAt(Instant.parse("2027-01-01T12:00:00Z"));
        NoteAuditRow result = processor.process(note);
        assertTrue(result.archived());
        assertTrue(result.pinned());
        assertTrue(result.hasReminder());
    }

    @Test
    void trashedFlagIsPreserved() throws Exception {
        Note note = new Note();
        note.setId(4L);
        note.setTrashed(true);
        assertTrue(processor.process(note).trashed());
    }
}
