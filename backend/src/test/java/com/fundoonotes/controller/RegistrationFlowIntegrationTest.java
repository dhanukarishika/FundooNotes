package com.fundoonotes.controller;

import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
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
class RegistrationFlowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NoteRepository notes;
    @Autowired LabelRepository labels;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void clean() {
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
    }

    private String registration() {
        return """
                {"firstName":"Rishika","lastName":"Dhanuka",
                "email":"RISHIKA@example.com","password":"SafePassword123"}
                """;
    }

    @Test
    void createsUserWithHashedPasswordAndSafeResponse() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registration()))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("rishika@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
        var stored = users.findByEmail("rishika@example.com").orElseThrow();
        assertTrue(encoder.matches("SafePassword123", stored.getPassword()));
        assertNotEquals("SafePassword123", stored.getPassword());
    }

    @Test
    void registeredAccountCanLogInAndFetchProfile() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registration())).andExpect(status().isCreated());
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"rishika@example.com\",\"password\":\"SafePassword123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(json).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("rishika@example.com"));
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                .content(registration())).andExpect(status().isCreated());
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                .content(registration())).andExpect(status().isConflict());
    }

    @Test
    void validationPreventsInvalidRegistration() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"\",\"email\":\"bad\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
        assertEquals(0, users.count());
    }
}
