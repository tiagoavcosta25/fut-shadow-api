package com.futshadow.api.session;

import com.futshadow.api.security.refresh_token.RefreshTokenProperties;
import com.futshadow.api.security.token.SecureTokenGenerator;
import com.futshadow.api.security.token.TokenHasher;
import com.futshadow.api.session.dto.CreatedRefreshToken;
import com.futshadow.api.session.exception.InvalidRefreshTokenException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenProperties refreshTokenProperties;
    private final SecureTokenGenerator secureTokenGenerator;
    private final TokenHasher tokenHasher;

    public RefreshTokenService(
            final RefreshTokenRepository refreshTokenRepository,
            final RefreshTokenProperties refreshTokenProperties,
            final SecureTokenGenerator secureTokenGenerator,
            final TokenHasher tokenHasher
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenProperties = refreshTokenProperties;
        this.secureTokenGenerator = secureTokenGenerator;
        this.tokenHasher = tokenHasher;
    }

    public RefreshToken findRefreshToken(final String token) {
        final String tokenHash = tokenHasher.hashToken(token);

        return refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidRefreshTokenException::new);
    }

    public CreatedRefreshToken createRefreshToken(final Session session) {
        final Instant sessionExpiresAt = session.getExpiresAt();
        final Instant refreshTokenExpiresAt = Instant.now().plus(refreshTokenProperties.expiration());

        final Instant expiresAt =
                refreshTokenExpiresAt.isBefore(sessionExpiresAt)
                        ? refreshTokenExpiresAt
                        : sessionExpiresAt;

        final String rawToken = secureTokenGenerator.generateRawToken();
        final String tokenHash = tokenHasher.hashToken(rawToken);

        final RefreshToken refreshToken = new RefreshToken(session, tokenHash, expiresAt);
        final RefreshToken savedRefreshToken = refreshTokenRepository.save(refreshToken);

        return new CreatedRefreshToken(savedRefreshToken, rawToken);
    }

    public void revokeAllBySessionUid(final UUID sessionUid) {
        refreshTokenRepository.revokeAllBySessionUid(sessionUid, Instant.now());
    }
}
