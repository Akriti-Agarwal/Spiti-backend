package org.project.spiti_valley.auth.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "JWT_SECRET=ThisIsOnlyAForLocalTestingSecretKey123456789",
        "spring.jpa.hibernate.ddl-auto=none",
        "FRONTEND_URL=http://localhost:5173"
})
class SockJsHandshakeSecurityTest {
    @Autowired
    private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void sockJsInfoEndpointPassesHttpSecurityFromConfiguredFrontend() throws Exception {
        mvc.perform(get("/ws/info").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk());
    }

    @Test
    void restEndpointsRemainJwtProtected() throws Exception {
        mvc.perform(get("/api/location/current/1"))
                .andExpect(status().isUnauthorized());
    }
}
