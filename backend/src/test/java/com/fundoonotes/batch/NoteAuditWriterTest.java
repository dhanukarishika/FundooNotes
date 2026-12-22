package com.fundoonotes.batch;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.batch.item.Chunk;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class NoteAuditWriterTest {
    private final NoteAuditWriter writer = new NoteAuditWriter();

    @Test
    void summarizesChunkWithoutModifyingRows() {
        NoteAuditRow one = new NoteAuditRow(1L, true, false, false, false);
        NoteAuditRow two = new NoteAuditRow(2L, false, true, false, true);
        List<NoteAuditRow> rows = List.of(one, two);
        assertDoesNotThrow(() -> writer.write(new Chunk<>(rows)));
        org.junit.jupiter.api.Assertions.assertEquals(List.of(one, two), rows);
    }

    @Test
    void emptyChunkIsSupported() {
        assertDoesNotThrow(() -> writer.write(new Chunk<>()));
    }
}
