package com.fundoonotes.config;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoggingOpenApiIntegrationTest {
    @Autowired MockMvc mvc;

    @Test
    void healthResponseHasGeneratedRequestId() throws Exception {
        String id = mvc.perform(get("/api/system/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists(RequestLoggingFilter.REQUEST_ID_HEADER))
                .andReturn().getResponse()
                .getHeader(RequestLoggingFilter.REQUEST_ID_HEADER);
        assertNotNull(id);
        assertEquals(id, UUID.fromString(id).toString());
    }

    @Test
    void requestIdsDifferAndIgnoreUntrustedHeader() throws Exception {
        String first = mvc.perform(get("/api/system/health").header("X-Request-ID", "attacker-controlled"))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getHeader(RequestLoggingFilter.REQUEST_ID_HEADER);
        String second = mvc.perform(get("/api/system/health"))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getHeader(RequestLoggingFilter.REQUEST_ID_HEADER);
        assertNotNull(first);
        assertNotNull(second);
        assertNotEquals(first, second);
        assertNotEquals("attacker-controlled", first);
    }

    @Test
    void openApiSpecDocumentsNotesAndBearerSecurity() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Fundoo Notes API"))
                .andExpect(jsonPath("$.paths['/api/notes']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void swaggerUiIsAccessible() throws Exception {
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location",
                        org.hamcrest.Matchers.containsString("swagger-ui")));
    }

    @Test
    void protectedApiStillRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/notes"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(RequestLoggingFilter.REQUEST_ID_HEADER));
    }
}
