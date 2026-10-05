package com.futshadow.api.session;

import com.futshadow.api.security.session.SessionProperties;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final SessionProperties sessionProperties;

    public SessionService(
            final SessionRepository sessionRepository,
            final SessionProperties sessionProperties
    ) {
        this.sessionRepository = sessionRepository;
        this.sessionProperties = sessionProperties;
    }

    public Session createSession(
            final UUID userUid,
            final String userAgent,
            final String ipAddress
    ) {
        final Instant expiresAt = Instant.now().plus(sessionProperties.expiration());
        final Session session = new Session(userUid, userAgent, ipAddress, expiresAt);

        return sessionRepository.save(session);
    }
}
