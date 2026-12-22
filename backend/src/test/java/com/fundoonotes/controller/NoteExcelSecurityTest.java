package com.fundoonotes.controller;

import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.entity.User;
import com.fundoonotes.security.JwtService;
import java.io.ByteArrayOutputStream;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "fundoo.jwt.enabled=true",
        "fundoo.jwt.secret-base64=VGhpcy1pcy1hLXRlc3Qta2V5LW9ubHktZm9yLWZ1bmRvby1ub3Rlcy0zMi1ieXRlcyE="
})
class NoteExcelSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NoteRepository notes;
    @Autowired LabelRepository labels;
    @Autowired JwtService jwt;
    private Long ownerId;
    private String token;

    @BeforeEach
    void init() {
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
        User user = new User();
        user.setFirstName("Excel");
        user.setEmail("excel-test@example.com");
        user.setPassword("test-only");
        ownerId = users.saveAndFlush(user).getId();
        token = jwt.generateToken(ownerId);
    }

    private byte[] sample() throws Exception {
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = book.createSheet("Notes");
            sheet.createRow(0).createCell(0).setCellValue("Title");
            sheet.getRow(0).createCell(1).setCellValue("Description");
            sheet.createRow(1).createCell(0).setCellValue("Imported");
            sheet.getRow(1).createCell(1).setCellValue("Content");
            book.write(out);
            return out.toByteArray();
        }
    }

    @Test
    void excelEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/notes/excel/export")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/notes/excel/import")
                .file(new MockMultipartFile("file", "notes.xlsx",
                        "application/octet-stream", sample())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void importAndExportWorkWithAuthenticatedUser() throws Exception {
        mvc.perform(multipart("/api/notes/excel/import")
                .file(new MockMultipartFile("file", "notes.xlsx",
                        "application/octet-stream", sample()))
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Imported"));
        assertEquals(1, notes.findByUserId(ownerId).size());
        mvc.perform(get("/api/notes/excel/export")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("fundoo-notes.xlsx")))
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @Test
    void invalidFileExtensionIsRejected() throws Exception {
        mvc.perform(multipart("/api/notes/excel/import")
                .file(new MockMultipartFile("file", "notes.txt", "text/plain", sample()))
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
