package com.futshadow.api.user_license_claim;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Embeddable
public class UserLicenseClaimId implements Serializable {

    @Column(name = "user_uid")
    private UUID userUid;

    @Column(name = "license_template_uid")
    private UUID licenseTemplateUid;

    protected UserLicenseClaimId() {}

    public UserLicenseClaimId(
            final UUID userUid,
            final UUID licenseTemplateUid
    ) {
        this.userUid = requireNonNull(userUid);
        this.licenseTemplateUid = requireNonNull(licenseTemplateUid);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        UserLicenseClaimId that = (UserLicenseClaimId) o;
        return Objects.equals(userUid, that.userUid) && Objects.equals(licenseTemplateUid, that.licenseTemplateUid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userUid, licenseTemplateUid);
    }

    @Override
    public String toString() {
        return "UserLicenseClaimId{" +
                "userUid=" + userUid +
                ", licenseTemplateUid=" + licenseTemplateUid +
                '}';
    }
}
