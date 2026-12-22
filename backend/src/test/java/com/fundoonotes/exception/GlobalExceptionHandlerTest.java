package com.fundoonotes.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import com.fundoonotes.dto.request.LoginRequestDto;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(GlobalExceptionHandlerTest.ErrorEndpointsConfiguration.class)
class GlobalExceptionHandlerTest {
    @Autowired private MockMvc mvc;

    @Test
    @WithMockUser
    void invalidDtoReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/private/validate").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    @WithMockUser
    void malformedJsonReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/private/validate").contentType(MediaType.APPLICATION_JSON)
                .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void missingTokenHasStructuredUnauthorizedResponse() throws Exception {
        mvc.perform(get("/api/private/example"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.statusCode").value(401));
    }

    @Test
    @WithMockUser
    void missingResourceUsesNotFound() throws Exception {
        mvc.perform(get("/api/private/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Requested note was not found"));
    }

    @Test
    @WithMockUser
    void duplicateResourceUsesConflict() throws Exception {
        mvc.perform(get("/api/private/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.statusCode").value(409));
    }

    @Test
    @WithMockUser
    void unexpectedErrorHidesInternalDetails() throws Exception {
        mvc.perform(get("/api/private/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected server error occurred"));
    }

    @TestConfiguration
    static class ErrorEndpointsConfiguration {
        @Bean
        ErrorEndpoints errorEndpoints() { return new ErrorEndpoints(); }
    }

    @RestController
    @RequestMapping("/api/private")
    static class ErrorEndpoints {
        @PostMapping("/validate")
        void validate(@Valid @RequestBody LoginRequestDto input) { }

        @GetMapping("/not-found")
        void missing() { throw new ResourceNotFoundException("Requested note was not found"); }

        @GetMapping("/duplicate")
        void duplicate() { throw new DuplicateResourceException("Label already exists"); }

        @GetMapping("/failure")
        void failure() { throw new IllegalStateException("secret internal details"); }
    }
}
