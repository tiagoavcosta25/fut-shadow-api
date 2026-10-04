package com.futshadow.api.unit.auth;

import com.futshadow.api.auth.AuthService;
import com.futshadow.api.auth.dto.RegisterRequest;
import com.futshadow.api.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.user.User;
import com.futshadow.api.user.UserRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Tag("unit")
class AuthServiceTest {

    private static final String MOCK_MAIL = "mock@mail.com";
    private static final String MOCK_PASSWORD = "mockPassword";
    private static final String MOCK_PASSWORD_HASH = "mockPasswordHash";
    private final RegisterRequest REQUEST = new RegisterRequest(MOCK_MAIL, MOCK_PASSWORD);
    private final User EXPECTED_RESULT = new User(MOCK_MAIL, MOCK_PASSWORD_HASH);

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    private final AuthService authService = new AuthService(userRepository, passwordEncoder);

    @Test
    void shouldRegisterUserWhenEmailDoesNotExist() {
        when(userRepository.existsByEmail(MOCK_MAIL)).thenReturn(false);
        when(passwordEncoder.encode(MOCK_PASSWORD)).thenReturn(MOCK_PASSWORD_HASH);
        when(userRepository.save(any(User.class))).thenReturn(EXPECTED_RESULT);

        final User actualResult = authService.register(REQUEST);

        verify(userRepository).existsByEmail(MOCK_MAIL);
        verify(passwordEncoder).encode(MOCK_PASSWORD);
        verify(userRepository).save(any(User.class));
        assertEquals(EXPECTED_RESULT, actualResult);
    }

    @Test
    void shouldThrowEmailAlreadyExistsExceptionWhenEmailAlreadyExists() {
        when(userRepository.existsByEmail(MOCK_MAIL)).thenReturn(true);

        final EmailAlreadyExistsException exception = assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(REQUEST)
        );

        assertEquals("Email already exists", exception.getMessage());

        verify(userRepository).existsByEmail(MOCK_MAIL);
        verifyNoInteractions(passwordEncoder);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldNormalizeEmailBeforeCheckingAndSaving() {
        final RegisterRequest request = new RegisterRequest("  MOCK@MAIL.COM  ", MOCK_PASSWORD);

        when(userRepository.existsByEmail(MOCK_MAIL)).thenReturn(false);
        when(passwordEncoder.encode(MOCK_PASSWORD)).thenReturn(MOCK_PASSWORD_HASH);
        when(userRepository.save(any(User.class))).thenReturn(EXPECTED_RESULT);

        authService.register(request);

        final ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).existsByEmail(MOCK_MAIL);
        verify(userRepository).save(userCaptor.capture());

        assertEquals(MOCK_MAIL, userCaptor.getValue().getEmail());
    }

    @Test
    void shouldHashPasswordBeforeSavingUser() {
        when(userRepository.existsByEmail(MOCK_MAIL)).thenReturn(false);
        when(passwordEncoder.encode(MOCK_PASSWORD)).thenReturn(MOCK_PASSWORD_HASH);
        when(userRepository.save(any(User.class))).thenReturn(EXPECTED_RESULT);

        authService.register(REQUEST);

        final ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(passwordEncoder).encode(MOCK_PASSWORD);
        verify(userRepository).save(userCaptor.capture());

        assertEquals(MOCK_PASSWORD_HASH, userCaptor.getValue().getPasswordHash());
    }
}