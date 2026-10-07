package com.futshadow.api.user_license_claim;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Embeddable
public class UserLicenseClaimId {

    @Column(name = "user_uid")
    private UUID userUid;

    @Column(name = "license_type_uid")
    private UUID licenseTypeUid;

    protected UserLicenseClaimId() {}

    public UserLicenseClaimId(
            final UUID userUid,
            final UUID licenseTypeUid
    ) {
        this.userUid = requireNonNull(userUid);
        this.licenseTypeUid = requireNonNull(licenseTypeUid);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        UserLicenseClaimId that = (UserLicenseClaimId) o;
        return Objects.equals(userUid, that.userUid) && Objects.equals(licenseTypeUid, that.licenseTypeUid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userUid, licenseTypeUid);
    }

    @Override
    public String toString() {
        return "UserLicenseClaimId{" +
                "userUid=" + userUid +
                ", licenseTypeUid=" + licenseTypeUid +
                '}';
    }
}
