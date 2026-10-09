package com.futshadow.api.user_license_claim;

import com.futshadow.api.license_template.LicenseTemplate;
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
    @MapsId("licenseTemplateUid")
    @JoinColumn(name = "license_template_uid", nullable = false)
    private LicenseTemplate licenseTemplate;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;

    protected UserLicenseClaim() {}

    public UserLicenseClaim(
            final UUID userUid,
            final LicenseTemplate licenseTemplate
    ) {
        this.licenseTemplate = licenseTemplate;

        this.id = new UserLicenseClaimId(
                requireNonNull(userUid),
                requireNonNull(licenseTemplate.getUid())
        );

        this.claimedAt = Instant.now();
    }
}
