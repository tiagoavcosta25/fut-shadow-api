package com.futshadow.api.integration.auth;

import com.futshadow.api.user.User;
import com.futshadow.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
public class RegisterIT {

    private static final String EMAIL = "integration@mail.com";
    private static final String VALID_PASSWORD = "validPassword";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void shouldRegisterUserAndPersistIt() throws Exception {
        mockMvc.perform(
                post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "INTegration@mail.com",
                                    "password": "validPassword"
                                }
                                """)
        )
                .andExpect(status().isCreated());

        final User user = userRepository.findByEmail(EMAIL).orElseThrow();

        assertEquals(EMAIL, user.getEmail());
        assertNotEquals(VALID_PASSWORD, user.getPasswordHash());
        assertTrue(passwordEncoder.matches(VALID_PASSWORD, user.getPasswordHash()));
        assertNotNull(user.getUid());
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists() throws Exception {
        mockMvc.perform(registerRequest())
                .andExpect(status().isCreated());

        mockMvc.perform(registerRequest())
                .andExpect(status().isConflict());

        assertEquals(1L, userRepository.count());
    }

    private MockHttpServletRequestBuilder registerRequest() {
        return post("/api/auth/register")
                .contentType(APPLICATION_JSON)
                .content("""
                    {
                        "email": "integration@mail.com",
                        "password": "validPassword"
                    }
                    """);
    }
}
