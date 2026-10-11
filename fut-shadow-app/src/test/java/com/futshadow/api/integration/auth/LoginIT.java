package com.futshadow.api.integration.auth;

import com.futshadow.api.identity.user.User;
import com.futshadow.api.identity.user.UserRepository;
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

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
public class LoginIT {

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
    void setUp() {
        userRepository.deleteAll();

        final User user = new User(
                EMAIL,
                passwordEncoder.encode(VALID_PASSWORD)
        );

        userRepository.save(user);
    }

    @Test
    void shouldLoginUserWithPersistedCredentials() throws Exception {
        mockMvc.perform(loginRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void shouldReturnUnauthorizedWhenCredentialsAreInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("""
                        {
                            "email": "invalid@mail.com",
                            "password": "validPassword"
                        }
                        """))
                .andExpect(status().isUnauthorized());
    }

    private MockHttpServletRequestBuilder loginRequest() {
        return post("/api/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                        {
                            "email": "integration@mail.com",
                            "password": "validPassword"
                        }
                        """);
    }
}
