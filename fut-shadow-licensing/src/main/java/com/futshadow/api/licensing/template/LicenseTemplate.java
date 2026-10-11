package com.futshadow.api.licensing.template;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "license_templates")
public class LicenseTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "code", length = 55, nullable = false, unique = true)
    private String code;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "valid_from", nullable = false)
    private Instant validFrom;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected LicenseTemplate() {}

    public LicenseTemplate(
            final String code,
            final UUID createdBy,
            final Instant validFrom,
            final Instant expiresAt
    ) {
        this.code = requireNonNull(code);
        this.createdBy = requireNonNull(createdBy);
        this.validFrom = requireNonNull(validFrom);
        this.expiresAt = requireNonNull(expiresAt);

        if (!expiresAt.isAfter(validFrom)) {
            throw new IllegalArgumentException(
                    "License template expiration must be after validFrom"
            );
        }

        this.createdAt = Instant.now();
    }

    public UUID getUid() {
        return uid;
    }

    public String getCode() {
        return code;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getValidFrom() {
        return validFrom;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "LicenseTemplate{" +
                "code='" + code + '\'' +
                ", createdBy=" + createdBy +
                ", validFrom=" + validFrom +
                ", expiresAt=" + expiresAt +
                ", createdAt=" + createdAt +
                '}';
    }
}
