package com.futshadow.api.identity.session;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "sessions")
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "user_uid", nullable = false)
    private UUID userUid;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected Session() {}

    public Session(
            final UUID userUid,
            final Instant expiresAt
    ) {
        this.userUid = Objects.requireNonNull(userUid);

        final Instant now = Instant.now();

        if (!expiresAt.isAfter(now)) {
            throw new IllegalArgumentException(
                    "Session expiration must be after creation"
            );
        }

        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    public Session(
            final UUID userUid,
            final String userAgent,
            final String ipAddress,
            final Instant expiresAt
    ) {
        this(userUid, expiresAt);
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
    }

    public UUID getUid() {
        return uid;
    }

    public UUID getUserUid() {
        return userUid;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void revoke() {
        if (revokedAt == null) {
            revokedAt = Instant.now();
        }
    }

    @Override
    public String toString() {
        return "Session{" +
                "userUid=" + uid +
                ", userUid=" + userUid +
                ", createdAt=" + createdAt +
                ", expiresAt=" + expiresAt +
                ", revokedAt=" + revokedAt +
                '}';
    }
}
