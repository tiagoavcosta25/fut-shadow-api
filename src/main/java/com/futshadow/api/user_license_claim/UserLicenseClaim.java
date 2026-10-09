package com.futshadow.api.user_license_claim;

import com.futshadow.api.license_template.LicenseTemplate;
import jakarta.persistence.*;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Entity
@Table(name = "user_license_claims")
public class UserLicenseClaim implements Persistable<UserLicenseClaimId> {

    @EmbeddedId
    private UserLicenseClaimId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("licenseTemplateUid")
    @JoinColumn(name = "license_template_uid", nullable = false)
    private LicenseTemplate licenseTemplate;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt;

    @Transient
    private boolean isNew = true;

    protected UserLicenseClaim() {}

    public UserLicenseClaim(
            final UUID userUid,
            final LicenseTemplate licenseTemplate
    ) {
        this.licenseTemplate = requireNonNull(licenseTemplate);

        this.id = new UserLicenseClaimId(
                requireNonNull(userUid),
                requireNonNull(licenseTemplate.getUid())
        );

        this.claimedAt = Instant.now();
    }

    @Override
    public @Nullable UserLicenseClaimId getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        this.isNew = false;
    }
}
