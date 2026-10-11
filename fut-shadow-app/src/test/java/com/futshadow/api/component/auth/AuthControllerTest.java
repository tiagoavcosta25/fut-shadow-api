package com.futshadow.api.component.auth;

import com.futshadow.api.identity.auth.AuthController;
import com.futshadow.api.identity.auth.AuthService;
import com.futshadow.api.identity.auth.dto.RegisterRequest;
import com.futshadow.api.identity.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.identity.user.User;
import com.futshadow.api.shared.web.WebConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(WebConfiguration.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void shouldRegisterUserWhenRequestIsValid() throws Exception {
        final User user =
                new User("mock@mail.com", "hashedPassword");

        final RegisterRequest request =
                new RegisterRequest(
                        "valid@mail.com",
                        "validPassword"
                );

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
                .andExpect(jsonPath("$.email")
                        .value("mock@mail.com"));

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
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_FAILED"));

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
        final RegisterRequest request =
                new RegisterRequest(
                        "valid@mail.com",
                        "validPassword"
                );

        when(authService.register(request))
                .thenThrow(new EmailAlreadyExistsException());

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
}