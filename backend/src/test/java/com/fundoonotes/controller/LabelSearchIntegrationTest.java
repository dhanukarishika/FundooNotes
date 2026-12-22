package com.fundoonotes.controller;

import com.fundoonotes.entity.Label;
import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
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
class LabelSearchIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NoteRepository notes;
    @Autowired LabelRepository labels;
    @Autowired JwtService jwt;
    private Long ownerId;
    private Long otherId;
    private String token;
    private String otherToken;

    @BeforeEach
    void setup() {
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
        ownerId = user("labels-owner@example.com").getId();
        otherId = user("labels-other@example.com").getId();
        token = jwt.generateToken(ownerId);
        otherToken = jwt.generateToken(otherId);
    }

    private User user(String email) {
        User u = new User();
        u.setFirstName("Test");
        u.setEmail(email);
        u.setPassword("test-only-encoded-placeholder");
        return users.saveAndFlush(u);
    }

    private Note note(Long uid, String title, String description, boolean trashed) {
        Note n = new Note();
        n.setUser(users.findById(uid).orElseThrow());
        n.setTitle(title);
        n.setDescription(description);
        n.setTrashed(trashed);
        return notes.saveAndFlush(n);
    }

    private Label label(Long uid, String name) {
        Label l = new Label();
        l.setUser(users.findById(uid).orElseThrow());
        l.setName(name);
        return labels.saveAndFlush(l);
    }

    @Test
    void createAndListLabels() throws Exception {
        mvc.perform(post("/api/labels").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Work\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Work"));
        mvc.perform(get("/api/labels").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/labels").header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void renamesLabelAndRejectsDuplicate() throws Exception {
        Label first = label(ownerId, "First");
        label(ownerId, "Second");
        mvc.perform(put("/api/labels/" + first.getId())
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Changed\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Changed"));
        mvc.perform(post("/api/labels").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Second\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsBlankLabel() throws Exception {
        mvc.perform(post("/api/labels").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void attachAndSearchNotesByLabel() throws Exception {
        Label label = label(ownerId, "Ideas");
        Note first = note(ownerId, "Plan", "Details", false);
        note(ownerId, "Other", null, false);
        mvc.perform(post("/api/labels/" + label.getId() + "/notes/" + first.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/labels/" + label.getId() + "/notes")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Plan"));
    }

    @Test
    void detachAndDeleteLabelWithoutDeletingNote() throws Exception {
        Label label = label(ownerId, "Archive");
        Note n = note(ownerId, "Keep me", null, false);
        mvc.perform(post("/api/labels/" + label.getId() + "/notes/" + n.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/labels/" + label.getId() + "/notes/" + n.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(post("/api/labels/" + label.getId() + "/notes/" + n.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/labels/" + label.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        assertTrue(notes.existsById(n.getId()));
        assertFalse(labels.existsById(label.getId()));
    }

    @Test
    void rejectsCrossAccountLabelAccess() throws Exception {
        Label foreign = label(otherId, "Private");
        Note own = note(ownerId, "Personal", null, false);
        mvc.perform(post("/api/labels/" + foreign.getId() + "/notes/" + own.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/labels/" + foreign.getId())
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Stolen\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/labels/" + foreign.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void labelCannotAttachToOtherUsersNote() throws Exception {
        Label ownLabel = label(ownerId, "Own");
        Note foreignNote = note(otherId, "Secret", null, false);
        mvc.perform(post("/api/labels/" + ownLabel.getId() + "/notes/" + foreignNote.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchMatchesTitleAndDescriptionAndIgnoresTrash() throws Exception {
        note(ownerId, "Spring Boot", "Lessons", false);
        note(ownerId, "Holiday", "spring break", false);
        note(ownerId, "Hidden spring", "Removed", true);
        note(otherId, "Other spring", "Not yours", false);
        mvc.perform(get("/api/notes/search").param("q", "spring")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void requiresTokenAndRejectsLabelingTrashedNote() throws Exception {
        Label ownLabel = label(ownerId, "Work");
        Note trashed = note(ownerId, "Deleted", null, true);
        mvc.perform(get("/api/labels")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notes/search").param("q", "test"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/labels/" + ownLabel.getId() + "/notes/" + trashed.getId())
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }
}
