package com.futshadow.api.licensing.license;

import com.futshadow.api.licensing.claim.UserLicenseClaimService;
import com.futshadow.api.licensing.template.LicenseTemplate;
import com.futshadow.api.licensing.template.LicenseTemplateService;
import com.futshadow.api.identity.user.UserService;
import com.futshadow.api.identity.user.exception.UserNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class LicenseService {

    private final UserService userService;
    private final LicenseTemplateService licenseTemplateService;
    private final UserLicenseClaimService userLicenseClaimService;
    private final LicenseRepository licenseRepository;

    public LicenseService(
            final UserService userService,
            final LicenseTemplateService licenseTemplateService,
            final UserLicenseClaimService userLicenseClaimService,
            final LicenseRepository licenseRepository
    ) {
        this.userService = userService;
        this.licenseTemplateService = licenseTemplateService;
        this.userLicenseClaimService = userLicenseClaimService;
        this.licenseRepository = licenseRepository;
    }

    @Transactional
    public License issueLicense(
            final UUID userUid,
            final String licenseTemplateCode
    ) {
        if (!userService.existsByUid(userUid)) {
            throw new UserNotFoundException();
        }

        final LicenseTemplate licenseTemplate = licenseTemplateService.findByCode(licenseTemplateCode);
        userLicenseClaimService.claim(userUid, licenseTemplate);

        final License license = new License(userUid, licenseTemplate);

        return licenseRepository.save(license);
    }

    public Optional<License> findActiveLicense(final UUID userUid) {
        return licenseRepository.findActiveLicense(userUid, Instant.now());
    }
}
