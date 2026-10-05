package com.futshadow.api.auth;

import com.futshadow.api.auth.dto.LoginRequest;
import com.futshadow.api.auth.dto.LoginResponse;
import com.futshadow.api.auth.dto.RegisterRequest;
import com.futshadow.api.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.auth.exception.InvalidCredentialsException;
import com.futshadow.api.security.jwt.JwtService;
import com.futshadow.api.user.User;
import com.futshadow.api.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            final UserRepository userRepository,
            final PasswordEncoder passwordEncoder,
            final JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public User register(final RegisterRequest request) {
        final String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        final String passwordHash = passwordEncoder.encode(request.password());
        final User user = new User(email, passwordHash);

        return userRepository.save(user);
    }

    public LoginResponse login(final LoginRequest request) {
        final String email = normalizeEmail(request.email());

        final User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        final String accessToken = jwtService.generateAccessToken(user);

        return new LoginResponse(user.getUid(), user.getEmail(), accessToken);
    }

    private String normalizeEmail(final String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
