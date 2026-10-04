package com.futshadow.api.component.auth;

import com.futshadow.api.auth.AuthController;
import com.futshadow.api.auth.AuthService;
import com.futshadow.api.auth.dto.RegisterRequest;
import com.futshadow.api.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.security.SecurityConfiguration;
import com.futshadow.api.user.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@WebMvcTest(AuthController.class)
@Import(SecurityConfiguration.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void shouldRegisterUserWhenRequestIsValid() throws Exception {
        final User user = new User("mock@mail.com", "hashedPassword");

        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(user);

        mockMvc.perform(
                post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "valid@mail.com",
                                    "password": "validPassword"
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("mock@mail.com"));
    }

    @Test
    void shouldReturnBadRequestWhenPasswordIsTooShort() throws Exception {
        mockMvc.perform(
                post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "valid@mail.com",
                                    "password": "invalid"
                                }
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.password").value(matchesPattern("size must be between 8 and \\d+")));
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
        mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(APPLICATION_JSON)
                                .content("""
                                {
                                    "email": "invalidmail.com",
                                    "password": "validPassword"
                                }
                                """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.email")
                        .value(matchesPattern("must be a well-formed email address"))
                );
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists() throws Exception {
        final RegisterRequest request = new RegisterRequest("valid@mail.com", "validPassword");
        when(authService.register(request)).thenThrow(new EmailAlreadyExistsException());

        mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(APPLICATION_JSON)
                                .content("""
                                {
                                    "email": "valid@mail.com",
                                    "password": "validPassword"
                                }
                                """)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("AUTH_EMAIL_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message")
                        .value("Email already exists"));
    }
}
