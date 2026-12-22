package com.fundoonotes.controller;

import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "fundoo.jwt.enabled=true",
        "fundoo.jwt.secret-base64=VGhpcy1pcy1hLXRlc3Qta2V5LW9ubHktZm9yLWZ1bmRvby1ub3Rlcy0zMi1ieXRlcyE="
})
class NoteControllerIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired LabelRepository labels;
    @Autowired NoteRepository notes;
    @Autowired JwtService jwtService;

    private Long ownerId;
    private Long otherUserId;
    private String ownerToken;
    private String otherToken;

    @BeforeEach
    void setUp() {
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
        ownerId = addUser("owner@example.com").getId();
        otherUserId = addUser("other@example.com").getId();
        ownerToken = jwtService.generateToken(ownerId);
        otherToken = jwtService.generateToken(otherUserId);
    }

    private User addUser(String email) {
        User user = new User();
        user.setFirstName("Test");
        user.setEmail(email);
        user.setPassword("encoded-test-placeholder");
        return users.saveAndFlush(user);
    }

    private Note addNote(Long userId, String title) {
        Note note = new Note();
        note.setUser(users.findById(userId).orElseThrow());
        note.setTitle(title);
        return notes.saveAndFlush(note);
    }

    @Test
    void createReturns201AndPersistsOwnedNote() throws Exception {
        mvc.perform(post("/api/notes").header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New note\",\"description\":\"Sample\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title").value("New note"))
                .andExpect(jsonPath("$.description").value("Sample"))
                .andExpect(jsonPath("$.createdAt").exists());

        assertEquals(1, notes.findByUserId(ownerId).size());
        assertEquals(ownerId, notes.findByUserId(ownerId).get(0).getUser().getId());
    }

    @Test
    void getAllReturnsOnlyCurrentUsersNotes() throws Exception {
        addNote(ownerId, "Mine");
        addNote(otherUserId, "Not mine");
        mvc.perform(get("/api/notes").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Mine"));
    }

    @Test
    void ownerCanReadAndUpdateNote() throws Exception {
        Note note = addNote(ownerId, "Before");
        mvc.perform(get("/api/notes/" + note.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Before"));
        mvc.perform(put("/api/notes/" + note.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"After\",\"description\":\"Edited\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("After"))
                .andExpect(jsonPath("$.description").value("Edited"));
        assertEquals("After", notes.findById(note.getId()).orElseThrow().getTitle());
    }

    @Test
    void ownerCanMoveNoteToTrash() throws Exception {
        Note note = addNote(ownerId, "Remove");
        mvc.perform(delete("/api/notes/" + note.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        assertTrue(notes.findById(note.getId()).orElseThrow().isTrashed());
    }

    @Test
    void otherUserCannotReadUpdateOrDeleteNote() throws Exception {
        Note note = addNote(ownerId, "Private");
        mvc.perform(get("/api/notes/" + note.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/notes/" + note.getId())
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Steal\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/notes/" + note.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        assertEquals("Private", notes.findById(note.getId()).orElseThrow().getTitle());
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/notes")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Unauthorized\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidNotesAreRejectedWithoutPersistence() throws Exception {
        mvc.perform(post("/api/notes")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
        assertTrue(notes.findByUserId(ownerId).isEmpty());
    }

    @Test
    void missingNoteReturns404() throws Exception {
        mvc.perform(get("/api/notes/999999")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound());
    }
}
