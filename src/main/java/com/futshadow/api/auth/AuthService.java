package com.futshadow.api.auth;

import com.futshadow.api.auth.dto.RegisterRequest;
import com.futshadow.api.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.user.User;
import com.futshadow.api.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(final UserRepository userRepository, final PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(final RegisterRequest request) {
        final String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        final String passwordHash = passwordEncoder.encode(request.password());
        final User user = new User(email, passwordHash);

        return userRepository.save(user);
    }
}
