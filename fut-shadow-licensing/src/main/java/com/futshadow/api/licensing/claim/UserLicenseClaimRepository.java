package com.futshadow.api.licensing.claim;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLicenseClaimRepository extends JpaRepository<UserLicenseClaim, UserLicenseClaimId> {
}