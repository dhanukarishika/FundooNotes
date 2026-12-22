package com.fundoonotes.controller;

import com.fundoonotes.entity.User;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.security.JwtService;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "fundoo.jwt.enabled=true",
    "fundoo.jwt.secret-base64=VGhpcy1pcy1hLXRlc3Qta2V5LW9ubHktZm9yLWZ1bmRvby1ub3Rlcy0zMi1ieXRlcyE="
})
class AuthenticationControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired LabelRepository labels;
    @Autowired NoteRepository notes;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtService jwtService;

    private Long id;

    @BeforeEach
    void saveUser() {
        // Notes refer to users by foreign key: clear child rows first.
        // Other integration tests share the same in-memory database.
        notes.deleteAll();
        labels.deleteAll();
        users.deleteAll();
        User user = new User();
        user.setFirstName("Rishika");
        user.setEmail("rishika@example.com");
        user.setPassword(passwordEncoder.encode("SecurePassword123"));
        id = users.saveAndFlush(user).getId();
    }

    @Test
    void validLoginReturnsBearerTokenAndAuthorizesProfile() throws Exception {
        String token = jwtService.generateToken(id);
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"email":"rishika@example.com","password":"SecurePassword123"}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("rishika@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void wrongPasswordReturnsUnauthorized() throws Exception {
        mvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"email":"rishika@example.com","password":"wrong-password"}
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deletedUserCannotReuseValidToken() throws Exception {
        String token = jwtService.generateToken(id);
        users.deleteById(id);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthRemainsPublic() throws Exception {
        mvc.perform(get("/api/system/health"))
                .andExpect(status().isOk());
    }
}
