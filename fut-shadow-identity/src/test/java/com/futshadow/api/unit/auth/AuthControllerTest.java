package com.futshadow.api.unit.auth;

import com.futshadow.api.identity.auth.AuthController;
import com.futshadow.api.identity.auth.AuthService;
import com.futshadow.api.identity.auth.dto.RegisterRequest;
import com.futshadow.api.identity.auth.dto.RegisterResponse;
import com.futshadow.api.identity.user.User;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@Tag("unit")
class AuthControllerTest {

    private static final String MOCK_MAIL = "mock@mail.com";
    private static final RegisterRequest REQUEST = new RegisterRequest(MOCK_MAIL, "mockpassword");

    private final AuthService authService = mock(AuthService.class);

    private final AuthController authController = new AuthController(authService);

    @Test
    void shouldRegisterUser() {
        final User mockUser = new User(MOCK_MAIL, "pwdHash");
        when(authService.register(REQUEST)).thenReturn(mockUser);

        final ResponseEntity<RegisterResponse> actualResult = authController.register(REQUEST);

        assertEquals(HttpStatus.CREATED, actualResult.getStatusCode());
        assertNotNull(actualResult.getBody());
        assertEquals(MOCK_MAIL, actualResult.getBody().email());
        verify(authService).register(REQUEST);
    }
}
