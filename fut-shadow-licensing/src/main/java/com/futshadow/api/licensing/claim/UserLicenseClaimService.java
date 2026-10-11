package com.futshadow.api.licensing.claim;

import com.futshadow.api.licensing.claim.exception.LicenseAlreadyClaimedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            final UUID licenseTemplateUid
    ) {
        final UserLicenseClaimId id =
                new UserLicenseClaimId(
                        userUid,
                        licenseTemplateUid
                );

        if (userLicenseClaimRepository.existsById(id)) {
            throw new LicenseAlreadyClaimedException();
        }

        final UserLicenseClaim claim = new UserLicenseClaim(userUid, licenseTemplateUid);

        userLicenseClaimRepository.save(claim);
    }
}
