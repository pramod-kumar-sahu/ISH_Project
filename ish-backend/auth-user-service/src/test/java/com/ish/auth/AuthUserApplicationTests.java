package com.ish.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Spring Boot context and HTTP smoke test for auth-user-service under the H2 test profile.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class AuthUserApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Application context loads and health endpoint returns UP with correlation ID")
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/auth/health")
                        .header("X-Correlation-Id", "sprint0-smoke-corr-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("auth-user-service"))
                .andExpect(jsonPath("$.correlationId").value("sprint0-smoke-corr-001"));
    }
}
