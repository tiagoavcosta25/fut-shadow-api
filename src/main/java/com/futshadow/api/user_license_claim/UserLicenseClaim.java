package com.futshadow.api.user_license_claim;

import com.futshadow.api.license_type.LicenseType;
import jakarta.persistence.*;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "user_license_claims")
public class UserLicenseClaim implements Serializable {

    @EmbeddedId
    private UserLicenseClaimId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("licenseTypeUid")
    @JoinColumn(name = "license_type_uid", nullable = false)
    private LicenseType licenseType;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;

    protected UserLicenseClaim() {}

    public UserLicenseClaim(
            final UUID userUid,
            final LicenseType licenseType
    ) {
        this.licenseType = licenseType;

        this.id = new UserLicenseClaimId(
                requireNonNull(userUid),
                requireNonNull(licenseType.getUid())
        );

        this.claimedAt = Instant.now();
    }
}
