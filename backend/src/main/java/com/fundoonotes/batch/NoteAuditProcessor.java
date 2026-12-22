package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

/** Maps notes to audit flags without exposing note contents or user information. */
@Component
public class NoteAuditProcessor implements ItemProcessor<Note, NoteAuditRow> {
    @Override
    public NoteAuditRow process(Note note) {
        return new NoteAuditRow(note.getId(), note.isPinned(), note.isArchived(),
                note.isTrashed(), note.getReminderAt() != null);
    }
}
