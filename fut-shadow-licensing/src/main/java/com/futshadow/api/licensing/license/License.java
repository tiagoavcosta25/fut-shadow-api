package com.futshadow.api.licensing.license;

import com.futshadow.api.licensing.template.LicenseTemplate;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "licenses")
public class License {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "user_uid", nullable = false)
    private UUID userUid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "license_template_uid", nullable = false)
    private LicenseTemplate licenseTemplate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected License() {}

    public License(
            final UUID userUid,
            final LicenseTemplate licenseTemplate
    ) {
        this.userUid = requireNonNull(userUid);
        this.licenseTemplate = requireNonNull(licenseTemplate);

        this.createdAt = Instant.now();
    }

    public UUID getUid() {
        return uid;
    }

    public UUID getUserUid() {
        return userUid;
    }

    public LicenseTemplate getLicenseTemplate() {
        return licenseTemplate;
    }

    public Instant getCreatedAt() {
        return createdAt;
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
        return "License{" +
                "uid=" + uid +
                ", userUid=" + userUid +
                ", createdAt=" + createdAt +
                ", revokedAt=" + revokedAt +
                '}';
    }
}
