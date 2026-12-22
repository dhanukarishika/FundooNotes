package com.fundoonotes.controller;

import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
class NoteReminderIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NoteRepository notes;
    @Autowired LabelRepository labels;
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
        User owner = user("reminders-owner@example.com");
        User other = user("reminders-other@example.com");
        ownerId = owner.getId();
        otherId = other.getId();
        token = jwt.generateToken(ownerId);
        otherToken = jwt.generateToken(otherId);
        noteId = note(ownerId, "Study plan").getId();
    }

    private User user(String email) {
        User u = new User();
        u.setFirstName("Test");
        u.setEmail(email);
        u.setPassword("test-hash-placeholder");
        return users.saveAndFlush(u);
    }

    private Note note(Long userId, String title) {
        Note n = new Note();
        n.setTitle(title);
        n.setUser(users.findById(userId).orElseThrow());
        return notes.saveAndFlush(n);
    }

    private String endpoint() { return "/api/notes/" + noteId + "/reminder"; }

    private String payload(Instant instant) {
        return "{\"reminderAt\":\"" + instant.toString() + "\"}";
    }

    @Test
    void schedulesReminderForAuthenticatedOwner() throws Exception {
        Instant when = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(payload(when)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noteId").value(noteId))
                .andExpect(jsonPath("$.title").value("Study plan"))
                .andExpect(jsonPath("$.reminderAt").isNotEmpty());
        assertEquals(when, notes.findById(noteId).orElseThrow().getReminderAt());
    }

    @Test
    void listsOnlyOwnersUpcomingReminders() throws Exception {
        Note foreign = note(otherId, "Other user");
        Instant when = Instant.now().plus(5, ChronoUnit.DAYS);
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(payload(when)))
                .andExpect(status().isOk());
        foreign.setReminderAt(when);
        notes.saveAndFlush(foreign);
        mvc.perform(get("/api/notes/reminders").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].noteId").value(noteId));
    }

    @Test
    void reschedulesAndClearsReminder() throws Exception {
        Instant first = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant second = Instant.now().plus(3, ChronoUnit.DAYS);
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(payload(first)))
                .andExpect(status().isOk());
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(payload(second)))
                .andExpect(status().isOk());
        mvc.perform(delete(endpoint()).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        assertNull(notes.findById(noteId).orElseThrow().getReminderAt());
    }

    @Test
    void rejectsPastOrMissingTime() throws Exception {
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(payload(Instant.now().minusSeconds(60))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reminderAt").exists());
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOtherUsersNote() throws Exception {
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload(Instant.now().plus(2, ChronoUnit.DAYS))))
                .andExpect(status().isNotFound());
        mvc.perform(delete(endpoint()).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsUnauthenticatedReminderRequests() throws Exception {
        mvc.perform(get("/api/notes/reminders")).andExpect(status().isUnauthorized());
        mvc.perform(put(endpoint()).contentType(MediaType.APPLICATION_JSON)
                .content(payload(Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void movingNoteToTrashClearsItsReminder() throws Exception {
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload(Instant.now().plus(2, ChronoUnit.DAYS))))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/notes/" + noteId + "/trash")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        assertNull(notes.findById(noteId).orElseThrow().getReminderAt());
    }

    @Test
    void cannotSetReminderOnTrashedNote() throws Exception {
        mvc.perform(patch("/api/notes/" + noteId + "/trash")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(put(endpoint()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload(Instant.now().plus(2, ChronoUnit.DAYS))))
                .andExpect(status().isConflict());
    }
}
