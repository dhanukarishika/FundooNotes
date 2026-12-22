package com.fundoonotes.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
class FinalUserJourneyIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NoteRepository notes;
    @Autowired LabelRepository labels;
    @Autowired ObjectMapper mapper;

    @BeforeEach
    void clean() {
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
    }

    private String register(String email) throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new Registration("User", "Test",
                        email, "LongSecurePassword123"))))
                .andExpect(status().isCreated());
        MvcResult login = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new Credentials(email, "LongSecurePassword123"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return "Bearer " + mapper.readTree(login.getResponse().getContentAsString())
                .get("token").asText();
    }

    private long create(String token, String title) throws Exception {
        MvcResult created = mvc.perform(post("/api/notes")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new NoteInput(title, "description"))))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void userJourneyFromRegistrationToTrashAndRestore() throws Exception {
        String token = register("journey@example.com");
        long id = create(token, "First idea");
        mvc.perform(get("/api/notes").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(put("/api/notes/" + id).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(new NoteInput("Updated idea", "edited"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated idea"));
        mvc.perform(get("/api/notes/search").param("q", "Updated")
                .header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch("/api/notes/" + id + "/pin").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pinned").value(true));
        mvc.perform(patch("/api/notes/" + id + "/archive").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(true));
        mvc.perform(get("/api/notes/archived").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch("/api/notes/" + id + "/unarchive").header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/notes/" + id).header("Authorization", token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notes/trash").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch("/api/notes/" + id + "/restore").header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notes").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        assertFalse(notes.findById(id).orElseThrow().isTrashed());
    }

    @Test
    void secondUserCannotReadOrModifyFirstUsersNotes() throws Exception {
        String owner = register("owner-journey@example.com");
        long id = create(owner, "Owner secret note");
        String other = register("other-journey@example.com");
        mvc.perform(get("/api/notes").header("Authorization", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/notes/" + id).header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/notes/" + id + "/pin").header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/notes/" + id).header("Authorization", other))
                .andExpect(status().isNotFound());
        assertFalse(notes.findById(id).orElseThrow().isTrashed());
    }

    @Test
    void labelsRemainOwnedByTheCorrectAccount() throws Exception {
        String owner = register("label-journey@example.com");
        long id = create(owner, "Labeled idea");
        MvcResult created = mvc.perform(post("/api/labels").header("Authorization", owner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Projects\"}"))
                .andExpect(status().isCreated()).andReturn();
        long labelId = mapper.readTree(created.getResponse().getContentAsString())
                .get("id").asLong();
        mvc.perform(post("/api/labels/" + labelId + "/notes/" + id)
                .header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get("/api/labels/" + labelId + "/notes").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        String other = register("label-other@example.com");
        mvc.perform(get("/api/labels/" + labelId + "/notes").header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/labels").header("Authorization", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void guestCannotReadPrivateNotesOrLabels() throws Exception {
        mvc.perform(get("/api/notes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/labels")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notes/trash")).andExpect(status().isUnauthorized());
    }

    private record Registration(String firstName, String lastName, String email, String password) {}
    private record Credentials(String email, String password) {}
    private record NoteInput(String title, String description) {}
}
