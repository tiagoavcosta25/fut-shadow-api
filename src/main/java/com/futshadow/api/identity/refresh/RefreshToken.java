package com.futshadow.api.identity.refresh;

import com.futshadow.api.identity.session.Session;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_uid", nullable = false)
    private Session session;

    @Column(name = "token_hash", length = 64, nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by_uid")
    private UUID replacedByUid;

    protected RefreshToken() {}

    public RefreshToken(
            final Session session,
            final String tokenHash,
            final Instant expiresAt
    ) {
        this.session = Objects.requireNonNull(session);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        Objects.requireNonNull(expiresAt);

        final Instant now = Instant.now();

        if (!expiresAt.isAfter(now)) {
            throw new IllegalArgumentException(
                "Refresh Token expiration must be after creation"
            );
        }

        if (expiresAt.isAfter(session.getExpiresAt())) {
            throw new IllegalArgumentException(
                    "Refresh token cannot expire after the session"
            );
        }

        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    public UUID getUid() {
        return uid;
    }

    public Session getSession() {
        return session;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public UUID getReplacedByUid() {
        return replacedByUid;
    }

    public void markAsUsed() {
        if (usedAt != null) {
            throw new IllegalStateException("Refresh token has already been used");
        }

        this.usedAt = Instant.now();
    }

    public void revoke() {
        if (revokedAt == null) {
            revokedAt = Instant.now();
        }
    }

    public void markAsReplaced(final UUID replacedByUid) {
        if (this.replacedByUid != null) {
            throw new IllegalStateException("Refresh token has already been replaced");
        }

        this.replacedByUid = Objects.requireNonNull(replacedByUid);
    }

    @Override
    public String toString() {
        return "RefreshToken{" +
                "userUid=" + uid +
                ", createdAt=" + createdAt +
                ", expiresAt=" + expiresAt +
                ", usedAt=" + usedAt +
                ", revokedAt=" + revokedAt +
                ", replacedByUid=" + replacedByUid +
                '}';
    }
}
