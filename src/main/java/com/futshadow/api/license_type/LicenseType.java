package com.futshadow.api.license_type;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "license_types")
public class LicenseType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "code", length = 55, nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "claim_policy", nullable = false, columnDefinition = "claim_policy")
    private ClaimPolicy claimPolicy;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected LicenseType() {}

    public LicenseType(
            final String code,
            final ClaimPolicy claimPolicy,
            final UUID createdBy
    ) {
        final Instant now = Instant.now();

        this.code = requireNonNull(code);
        this.claimPolicy = requireNonNull(claimPolicy);
        this.createdBy = requireNonNull(createdBy);
        this.createdAt = now;
    }

    public UUID getUid() {
        return uid;
    }

    public String getCode() {
        return code;
    }

    public ClaimPolicy getClaimPolicy() {
        return claimPolicy;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "LicenseType{" +
                "code='" + code + '\'' +
                ", claimPolicy=" + claimPolicy +
                ", createdBy=" + createdBy +
                ", createdAt=" + createdAt +
                '}';
    }
}
