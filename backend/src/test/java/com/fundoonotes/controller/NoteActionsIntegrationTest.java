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
class NoteActionsIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired LabelRepository labels;
    @Autowired NoteRepository notes;
    @Autowired JwtService jwt;
    private Long ownerId;
    private Long otherId;
    private Long noteId;
    private String token;
    private String otherToken;

    @BeforeEach
    void setup() {
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
        User owner = createUser("owner-actions@example.com");
        User other = createUser("other-actions@example.com");
        ownerId = owner.getId();
        otherId = other.getId();
        token = jwt.generateToken(ownerId);
        otherToken = jwt.generateToken(otherId);
        Note note = new Note();
        note.setUser(owner);
        note.setTitle("Plan");
        noteId = notes.saveAndFlush(note).getId();
    }

    private User createUser(String email) {
        User user = new User();
        user.setFirstName("Test");
        user.setEmail(email);
        user.setPassword("not-a-real-password-test-only");
        return users.saveAndFlush(user);
    }

    private String url(String suffix) { return "/api/notes/" + noteId + suffix; }

    @Test
    void pinAndUnpin() throws Exception {
        mvc.perform(patch(url("/pin")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pinned").value(true));
        mvc.perform(patch(url("/unpin")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pinned").value(false));
    }

    @Test
    void archiveAndListArchived() throws Exception {
        mvc.perform(patch(url("/archive")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(true));
        mvc.perform(get("/api/notes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/notes/archived").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch(url("/unarchive")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    void archiveClearsPinAndPinUnarchives() throws Exception {
        mvc.perform(patch(url("/pin")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(patch(url("/archive")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pinned").value(false));
        mvc.perform(patch(url("/pin")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(false));
    }

    @Test
    void moveToTrashAndRestore() throws Exception {
        mvc.perform(delete(url("")).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notes/trash").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/notes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch(url("/restore")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.trashed").value(false));
        assertFalse(notes.findById(noteId).orElseThrow().isTrashed());
    }

    @Test
    void permanentDeleteOnlyAfterTrash() throws Exception {
        mvc.perform(delete(url("/permanent")).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
        mvc.perform(patch(url("/trash")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(delete(url("/permanent")).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        assertTrue(notes.findById(noteId).isEmpty());
    }

    @Test
    void invalidTransitionsReturnConflict() throws Exception {
        mvc.perform(patch(url("/restore")).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
        mvc.perform(patch(url("/trash")).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(patch(url("/pin")).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void otherUserCannotChangeStatusOrDelete() throws Exception {
        mvc.perform(patch(url("/archive")).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mvc.perform(patch(url("/trash")).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mvc.perform(delete(url("/permanent")).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        assertFalse(notes.findById(noteId).orElseThrow().isTrashed());
    }

    @Test
    void allActionsRequireAuthentication() throws Exception {
        mvc.perform(patch(url("/pin"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notes/trash")).andExpect(status().isUnauthorized());
    }
}
