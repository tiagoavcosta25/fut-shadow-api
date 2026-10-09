package com.futshadow.api.user_license_claim;

import com.futshadow.api.license_template.LicenseTemplate;
import com.futshadow.api.user_license_claim.exception.LicenseAlreadyClaimedException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UserLicenseClaimService {

    private final UserLicenseClaimRepository userLicenseClaimRepository;

    public UserLicenseClaimService(final UserLicenseClaimRepository userLicenseClaimRepository) {
        this.userLicenseClaimRepository = userLicenseClaimRepository;
    }

    @Transactional
    public void claim(
            final UUID userUid,
            final LicenseTemplate licenseTemplate
    ) {
        final UserLicenseClaimId id =
                new UserLicenseClaimId(
                        userUid,
                        licenseTemplate.getUid()
                );

        if (userLicenseClaimRepository.existsById(id)) {
            throw new LicenseAlreadyClaimedException();
        }

        final UserLicenseClaim claim = new UserLicenseClaim(userUid, licenseTemplate);

        userLicenseClaimRepository.save(claim);
    }
}
