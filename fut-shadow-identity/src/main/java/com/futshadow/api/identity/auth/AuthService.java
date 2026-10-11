package com.futshadow.api.identity.auth;

import com.futshadow.api.identity.auth.dto.*;
import com.futshadow.api.identity.auth.exception.EmailAlreadyExistsException;
import com.futshadow.api.identity.auth.exception.InvalidCredentialsException;
import com.futshadow.api.security.jwt.AccessTokenSubject;
import com.futshadow.api.security.jwt.JwtService;
import com.futshadow.api.identity.refresh.RefreshToken;
import com.futshadow.api.identity.refresh.RefreshTokenService;
import com.futshadow.api.identity.session.Session;
import com.futshadow.api.identity.session.SessionService;
import com.futshadow.api.identity.refresh.dto.CreatedRefreshToken;
import com.futshadow.api.identity.refresh.exception.InvalidRefreshTokenException;
import com.futshadow.api.identity.user.User;
import com.futshadow.api.identity.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionService sessionService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            final UserRepository userRepository,
            final PasswordEncoder passwordEncoder,
            final JwtService jwtService,
            final SessionService sessionService,
            final RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.sessionService = sessionService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public User register(final RegisterRequest request) {
        final String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        final String passwordHash = passwordEncoder.encode(request.password());
        final User user = new User(email, passwordHash);

        return userRepository.save(user);
    }

    @Transactional
    public LoginResponse login(
            final LoginRequest request,
            final String userAgent,
            final String ipAddress
    ) {
        final String email = normalizeEmail(request.email());

        final User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        final Session session = sessionService.createSession(user.getUid(), userAgent, ipAddress);
        final String refreshToken = refreshTokenService.createRefreshToken(session).rawToken();
        final AccessTokenSubject accessTokenSubject =
                new AccessTokenSubject(
                        user.getUid(),
                        session.getUid(),
                        user.getRole().toString()
                );
        final String accessToken = jwtService.generateAccessToken(accessTokenSubject);

        return new LoginResponse(user.getUid(), user.getEmail(), accessToken, refreshToken);
    }

    @Transactional
    public void logout(final UUID sessionUid) {
        sessionService.revokeSessionByUid(sessionUid);
        refreshTokenService.revokeAllBySessionUid(sessionUid);
    }

    @Transactional
    public RefreshTokenResponse refreshToken(final RefreshTokenRequest request) {
        final RefreshToken oldRefreshToken = refreshTokenService.findRefreshToken(request.refreshToken());
        final Session session = oldRefreshToken.getSession();

        if (!isRefreshTokenValid(session, oldRefreshToken)) {
            throw new InvalidRefreshTokenException();
        }

        final User user = userRepository
                .findById(session.getUserUid())
                .orElseThrow(InvalidRefreshTokenException::new);

        oldRefreshToken.markAsUsed();

        final CreatedRefreshToken createdRefreshToken = refreshTokenService.createRefreshToken(session);
        final RefreshToken refreshToken = createdRefreshToken.refreshToken();
        final String rawRefreshToken = createdRefreshToken.rawToken();
        final AccessTokenSubject accessTokenSubject =
                new AccessTokenSubject(
                        user.getUid(),
                        session.getUid(),
                        user.getRole().toString()
                );
        final String accessToken = jwtService.generateAccessToken(accessTokenSubject);

        oldRefreshToken.markAsReplaced(refreshToken.getUid());

        return new RefreshTokenResponse(user.getUid(), accessToken, rawRefreshToken);
    }

    private String normalizeEmail(final String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isRefreshTokenValid(
            final Session session,
            final RefreshToken refreshToken
    ) {
        final Instant now = Instant.now();

        return session.getExpiresAt().isAfter(now)
                && session.getRevokedAt() == null
                && refreshToken.getExpiresAt().isAfter(now)
                && refreshToken.getRevokedAt() == null
                && refreshToken.getUsedAt() == null;
    }
}
