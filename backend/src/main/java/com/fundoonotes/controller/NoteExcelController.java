package com.fundoonotes.controller;

import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.excel.NoteExcelService;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notes/excel")
public class NoteExcelController {
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private final NoteExcelService excel;
    public NoteExcelController(NoteExcelService excel) { this.excel = excel; }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"fundoo-notes.xlsx\"")
                .contentType(XLSX).body(excel.exportActiveNotes(userId));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<NoteResponseDto>> importWorkbook(
            @AuthenticationPrincipal Long userId,
            @RequestParam("file") MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        if (file.isEmpty() || file.getSize() > MAX_BYTES || name == null
                || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Upload a nonempty .xlsx file up to 2 MB");
        }
        try (var input = file.getInputStream()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(excel.importNotes(userId, input));
        }
    }
}
