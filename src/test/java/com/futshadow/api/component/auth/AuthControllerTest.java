package com.futshadow.api.component.auth;

import com.futshadow.api.auth.AuthController;
import com.futshadow.api.auth.AuthService;
import com.futshadow.api.auth.dto.LoginRequest;
import com.futshadow.api.auth.dto.RegisterRequest;
import com.futshadow.api.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.auth.exception.InvalidCredentialsException;
import com.futshadow.api.common.web.WebConfiguration;
import com.futshadow.api.security.SecurityConfiguration;
import com.futshadow.api.user.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@WebMvcTest(AuthController.class)
@Import({
        SecurityConfiguration.class,
        WebConfiguration.class
})
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void shouldRegisterUserWhenRequestIsValid() throws Exception {
        final User user = new User("mock@mail.com", "hashedPassword");
        final RegisterRequest request = new RegisterRequest("valid@mail.com", "validPassword");

        when(authService.register(request))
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

        verify(authService).register(request);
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
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(authService);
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
                        .value("VALIDATION_FAILED"));

        verifyNoInteractions(authService);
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
                        .value("AUTH_EMAIL_ALREADY_EXISTS"));

        verify(authService).register(request);
    }

    /*
    @Test
    void shouldLoginUserWhenCredentialsAreValid() throws Exception {
        final User user = new User("mock@mail.com", "hashedPassword");
        final LoginRequest request = new LoginRequest("valid@mail.com", "validPassword");

        when(authService.login((request)))
                .thenReturn(user);

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(APPLICATION_JSON)
                                .content("""
                                {
                                    "email": "valid@mail.com",
                                    "password": "validPassword"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("mock@mail.com"));

        verify(authService).login(request);
    }

    @Test
    void shouldReturnUnauthorizedWhenCredentialsAreInvalid() throws Exception {
        final LoginRequest request =
                new LoginRequest("invalid@mail.com", "invalidPassword");

        when(authService.login(request))
                .thenThrow(new InvalidCredentialsException());

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(APPLICATION_JSON)
                                .content("""
                                {
                                    "email": "invalid@mail.com",
                                    "password": "invalidPassword"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("AUTH_INVALID_CREDENTIALS"));

        verify(authService).login(request);
    }

    @Test
    void shouldReturnBadRequestWhenLoginRequestIsInvalid() throws Exception {
        mockMvc.perform(
                        post("/api/auth/login")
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
                        .value("VALIDATION_FAILED"));

        verifyNoInteractions(authService);
    }
     */
}
