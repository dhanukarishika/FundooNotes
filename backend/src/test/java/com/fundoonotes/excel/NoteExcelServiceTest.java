package com.fundoonotes.excel;

import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.service.NoteService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NoteExcelServiceTest {
    private final NoteService notes = mock(NoteService.class);
    private final NoteExcelService excel = new NoteExcelService(notes);

    private byte[] workbook(String[][] rows) throws Exception {
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = book.createSheet("Notes");
            int r = 0;
            for (String[] values : rows) {
                var row = sheet.createRow(r++);
                for (int c = 0; c < values.length; c++) row.createCell(c).setCellValue(values[c]);
            }
            book.write(out);
            return out.toByteArray();
        }
    }

    @Test
    void exportContainsOnlyOwnersActiveNotes() throws Exception {
        when(notes.getAll(8L)).thenReturn(List.of(
                new NoteResponseDto(1L, "Meeting", "Private notes", false, false,
                        false, null, null)));
        byte[] output = excel.exportActiveNotes(8L);
        try (var book = WorkbookFactory.create(new ByteArrayInputStream(output))) {
            assertEquals("Title", book.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertEquals("Meeting", book.getSheetAt(0).getRow(1).getCell(0).getStringCellValue());
            assertEquals("Private notes", book.getSheetAt(0).getRow(1).getCell(1).getStringCellValue());
        }
        verify(notes).getAll(8L);
    }

    @Test
    void importsValidNotesForCurrentUser() throws Exception {
        byte[] data = workbook(new String[][]{
                {"Title", "Description"}, {"Important", "Buy milk"}, {"Study", "Java"}
        });
        var created = excel.importNotes(9L, new ByteArrayInputStream(data));
        assertEquals(2, created.size());
        verify(notes).create(9L, new NoteRequestDto("Important", "Buy milk"));
        verify(notes).create(9L, new NoteRequestDto("Study", "Java"));
    }

    @Test
    void invalidRowStopsAllWrites() throws Exception {
        byte[] data = workbook(new String[][]{
                {"Title", "Description"}, {"Valid", "First"}, {"", "Missing title"}
        });
        assertThrows(ResponseStatusException.class,
                () -> excel.importNotes(9L, new ByteArrayInputStream(data)));
        verify(notes, never()).create(anyLong(), any());
    }

    @Test
    void rejectsInvalidHeaderAndEmptyWorkbook() throws Exception {
        byte[] bad = workbook(new String[][]{{"Wrong", "Description"}, {"Note", "Body"}});
        assertThrows(ResponseStatusException.class,
                () -> excel.importNotes(9L, new ByteArrayInputStream(bad)));
        byte[] empty = workbook(new String[][]{{"Title", "Description"}});
        assertThrows(ResponseStatusException.class,
                () -> excel.importNotes(9L, new ByteArrayInputStream(empty)));
    }

    @Test
    void rejectsFormulaCellAndExtraColumn() throws Exception {
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = book.createSheet("Notes");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Title");
            header.createCell(1).setCellValue("Description");
            var row = sheet.createRow(1);
            row.createCell(0).setCellFormula("2+2");
            row.createCell(1).setCellValue("Body");
            book.write(out);
            assertThrows(ResponseStatusException.class,
                    () -> excel.importNotes(9L, new ByteArrayInputStream(out.toByteArray())));
        }
        byte[] extra = workbook(new String[][]{
                {"Title", "Description"}, {"Note", "Body", "Extra"}
        });
        assertThrows(ResponseStatusException.class,
                () -> excel.importNotes(9L, new ByteArrayInputStream(extra)));
    }
}
