package com.fundoonotes.excel;

import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.service.NoteService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NoteExcelService {
    public static final int MAX_ROWS = 200;
    private final NoteService notes;

    public NoteExcelService(NoteService notes) { this.notes = notes; }

    /** Export active notes belonging to this authenticated user. */
    public byte[] exportActiveNotes(Long userId) {
        List<NoteResponseDto> owned = notes.getAll(userId);
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Notes");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Title");
            header.createCell(1).setCellValue("Description");
            int index = 1;
            for (NoteResponseDto note : owned) {
                Row row = sheet.createRow(index++);
                row.createCell(0).setCellValue(note.title());
                row.createCell(1).setCellValue(note.description() == null ? "" : note.description());
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not generate Excel export", ex);
        }
    }

    /** Validate all rows before any write. Roll back the import on database failure. */
    @Transactional
    public List<NoteResponseDto> importNotes(Long userId, InputStream input) {
        List<NoteRequestDto> parsed = parse(input);
        List<NoteResponseDto> created = new ArrayList<>();
        for (NoteRequestDto row : parsed) created.add(notes.create(userId, row));
        return created;
    }

    private List<NoteRequestDto> parse(InputStream input) {
        try (Workbook workbook = WorkbookFactory.create(input)) {
            if (workbook.getNumberOfSheets() != 1) throw invalid("Expected one worksheet");
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter format = new DataFormatter();
            Row header = sheet.getRow(0);
            if (header == null || !"Title".equals(readText(header.getCell(0), format))
                    || !"Description".equals(readText(header.getCell(1), format))
                    || hasContent(header.getCell(2))) throw invalid("Expected columns: Title, Description");
            List<NoteRequestDto> records = new ArrayList<>();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String title = readText(row.getCell(0), format).trim();
                String description = readText(row.getCell(1), format);
                if (title.isBlank() && description.isBlank()) continue;
                if (hasContent(row.getCell(2))) throw invalid("Extra column at row " + (i + 1));
                if (title.isBlank() || title.length() > 255 || description.length() > 10000) {
                    throw invalid("Invalid note at row " + (i + 1));
                }
                records.add(new NoteRequestDto(title, description));
                if (records.size() > MAX_ROWS) throw invalid("Maximum of 200 notes per import");
            }
            if (records.isEmpty()) throw invalid("No notes found");
            return records;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw invalid("Invalid .xlsx workbook");
        }
    }

    private boolean hasContent(Cell cell) {
        return cell != null && cell.getCellType() != CellType.BLANK;
    }

    private String readText(Cell cell, DataFormatter format) {
        if (!hasContent(cell)) return "";
        if (cell.getCellType() != CellType.STRING) throw invalid("Only text cells are supported");
        return format.formatCellValue(cell);
    }

    private ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
