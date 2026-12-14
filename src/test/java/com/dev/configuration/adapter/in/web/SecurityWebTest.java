package com.dev.configuration.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.security.jwt.secret=test-jwt-secret-key-at-least-32-bytes-long",
        "app.security.jwt.principal-claim=sub"
})
class SecurityWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicConfig_isPermitAll_evenWhenNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/config/missing-spec-for-security-test"))
                .andExpect(status().isNotFound());
    }

    @Test
    void internalSpecs_withoutToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/internal/configuration-specs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void internalSpecs_withJwt_isNotUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/internal/configuration-specs").with(jwt()))
                .andExpect(status().isOk());
    }
}
