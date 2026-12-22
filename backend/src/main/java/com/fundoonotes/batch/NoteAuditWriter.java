package com.fundoonotes.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

/**
 * A non-destructive batch writer. Only aggregate counts are logged; never
 * log note titles, descriptions, user emails, or other personal content.
 */
@Component
public class NoteAuditWriter implements ItemWriter<NoteAuditRow> {
    private static final Logger log = LoggerFactory.getLogger(NoteAuditWriter.class);

    @Override
    public void write(Chunk<? extends NoteAuditRow> chunk) {
        long archived = chunk.getItems().stream().filter(NoteAuditRow::archived).count();
        long trashed = chunk.getItems().stream().filter(NoteAuditRow::trashed).count();
        long pinned = chunk.getItems().stream().filter(NoteAuditRow::pinned).count();
        long reminders = chunk.getItems().stream().filter(NoteAuditRow::hasReminder).count();
        log.info("Note audit chunk: records={} archived={} trashed={} pinned={} reminders={}",
                chunk.size(), archived, trashed, pinned, reminders);
    }
}
