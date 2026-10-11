//package com.futshadow.api.unit.auth;
//
//import com.futshadow.api.identity.auth.AuthService;
//import com.futshadow.api.identity.auth.dto.LoginRequest;
//import com.futshadow.api.identity.auth.dto.RegisterRequest;
//import com.futshadow.api.identity.auth.exception.EmailAlreadyExistsException;
//import com.futshadow.api.security.jwt.JwtService;
//import com.futshadow.api.identity.user.User;
//import com.futshadow.api.identity.user.UserRepository;
//import org.junit.jupiter.api.Tag;
//import org.junit.jupiter.api.Test;
//import org.mockito.ArgumentCaptor;
//import org.springframework.security.crypto.password.PasswordEncoder;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.*;
//
//@Tag("unit")
//class AuthServiceTest {
//
//    private static final String VALID_MAIL = "mock@mail.com";
//    private static final String VALID_PASSWORD = "mockPassword";
//    private static final String VALID_PASSWORD_HASH = "mockPasswordHash";
//    private static final RegisterRequest REGISTER_REQUEST = new RegisterRequest(VALID_MAIL, VALID_PASSWORD);
//    private static final LoginRequest LOGIN_REQUEST = new LoginRequest(VALID_MAIL, VALID_PASSWORD);
//    private static final User EXPECTED_USER = new User(VALID_MAIL, VALID_PASSWORD_HASH);
//
//    private final UserRepository userRepository = mock(UserRepository.class);
//    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
//    private final JwtService jwtService = mock(JwtService.class);
//
//    private final AuthService authService = new AuthService(userRepository, passwordEncoder, jwtService);
//
//    @Test
//    void shouldRegisterUserWhenEmailDoesNotExist() {
//        when(userRepository.existsByEmail(VALID_MAIL)).thenReturn(false);
//        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn(VALID_PASSWORD_HASH);
//        when(userRepository.save(any(User.class))).thenReturn(EXPECTED_USER);
//
//        final User actualResult = authService.register(REGISTER_REQUEST);
//
//        verify(userRepository).existsByEmail(VALID_MAIL);
//        verify(passwordEncoder).encode(VALID_PASSWORD);
//        verify(userRepository).save(any(User.class));
//        assertSame(EXPECTED_USER, actualResult);
//    }
//
//    @Test
//    void shouldThrowEmailAlreadyExistsExceptionWhenEmailAlreadyExists() {
//        when(userRepository.existsByEmail(VALID_MAIL)).thenReturn(true);
//
//        final EmailAlreadyExistsException exception = assertThrows(
//                EmailAlreadyExistsException.class,
//                () -> authService.register(REGISTER_REQUEST)
//        );
//
//        assertEquals("Email already exists", exception.getMessage());
//
//        verify(userRepository).existsByEmail(VALID_MAIL);
//        verifyNoInteractions(passwordEncoder);
//        verify(userRepository, never()).save(any(User.class));
//    }
//
//    @Test
//    void shouldNormalizeEmailBeforeCheckingAndSaving() {
//        final RegisterRequest request = new RegisterRequest("  MOCK@MAIL.COM  ", VALID_PASSWORD);
//
//        when(userRepository.existsByEmail(VALID_MAIL)).thenReturn(false);
//        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn(VALID_PASSWORD_HASH);
//        when(userRepository.save(any(User.class))).thenReturn(EXPECTED_USER);
//
//        authService.register(request);
//
//        final ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
//
//        verify(userRepository).existsByEmail(VALID_MAIL);
//        verify(userRepository).save(userCaptor.capture());
//
//        assertEquals(VALID_MAIL, userCaptor.getValue().getEmail());
//    }
//
//    @Test
//    void shouldHashPasswordBeforeSavingUser() {
//        when(userRepository.existsByEmail(VALID_MAIL)).thenReturn(false);
//        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn(VALID_PASSWORD_HASH);
//        when(userRepository.save(any(User.class))).thenReturn(EXPECTED_USER);
//
//        authService.register(REGISTER_REQUEST);
//
//        final ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
//
//        verify(passwordEncoder).encode(VALID_PASSWORD);
//        verify(userRepository).save(userCaptor.capture());
//
//        assertEquals(VALID_PASSWORD_HASH, userCaptor.getValue().getPasswordHash());
//    }
//
//    /*
//    @Test
//    void shouldLoginUserWhenCredentialsAreValid() {
//        when(userRepository.findByEmail(VALID_MAIL)).thenReturn(Optional.of(EXPECTED_USER));
//        when(passwordEncoder.matches(VALID_PASSWORD, VALID_PASSWORD_HASH)).thenReturn(true);
//
//        final User actualResult = authService.login(LOGIN_REQUEST);
//
//        verify(userRepository).findByEmail(VALID_MAIL);
//        verify(passwordEncoder).matches(VALID_PASSWORD, VALID_PASSWORD_HASH);
//        assertSame(EXPECTED_USER, actualResult);
//    }
//
//    @Test
//    void shouldThrowInvalidCredentialsWhenEmailDoesNotExist() {
//        when(userRepository.findByEmail(VALID_MAIL)).thenReturn(Optional.empty());
//
//        final InvalidCredentialsException exception = assertThrows(
//                InvalidCredentialsException.class,
//                () -> authService.login(LOGIN_REQUEST)
//        );
//
//        assertEquals("Invalid credentials", exception.getMessage());
//
//        verify(userRepository).findByEmail(VALID_MAIL);
//        verifyNoInteractions(passwordEncoder);
//    }
//
//    @Test
//    void shouldThrowInvalidCredentialsWhenPasswordDoesNotMatch() {
//        when(userRepository.findByEmail(VALID_MAIL)).thenReturn(Optional.of(EXPECTED_USER));
//        when(passwordEncoder.matches(VALID_PASSWORD, VALID_PASSWORD_HASH)).thenReturn(false);
//
//        final InvalidCredentialsException exception = assertThrows(
//                InvalidCredentialsException.class,
//                () -> authService.login(LOGIN_REQUEST)
//        );
//
//        assertEquals("Invalid credentials", exception.getMessage());
//
//        verify(userRepository).findByEmail(VALID_MAIL);
//        verify(passwordEncoder).matches(VALID_PASSWORD, VALID_PASSWORD_HASH);
//    }
//
//    @Test
//    void shouldNormalizeEmailBeforeFindingUser() {
//        final LoginRequest request = new LoginRequest("  MOCK@MAIL.COM  ", VALID_PASSWORD);
//
//        when(userRepository.findByEmail(VALID_MAIL)).thenReturn(Optional.of(EXPECTED_USER));
//        when(passwordEncoder.matches(VALID_PASSWORD, VALID_PASSWORD_HASH)).thenReturn(true);
//
//        authService.login(request);
//
//        verify(userRepository).findByEmail(VALID_MAIL);
//    }
//     */
//}