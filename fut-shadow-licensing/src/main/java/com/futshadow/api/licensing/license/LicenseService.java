package com.futshadow.api.licensing.license;

import com.futshadow.api.identity.user.UserService;
import com.futshadow.api.identity.user.exception.UserNotFoundException;
import com.futshadow.api.licensing.api.ActiveLicense;
import com.futshadow.api.licensing.api.IssuedLicense;
import com.futshadow.api.licensing.claim.UserLicenseClaimService;
import com.futshadow.api.licensing.template.LicenseTemplate;
import com.futshadow.api.licensing.template.LicenseTemplateRepository;
import com.futshadow.api.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class LicenseService {

    private final UserService userService;
    private final UserLicenseClaimService userLicenseClaimService;
    private final LicenseRepository licenseRepository;
    private final LicenseTemplateRepository licenseTemplateRepository;

    public LicenseService(
            final UserService userService,
            final UserLicenseClaimService userLicenseClaimService,
            final LicenseRepository licenseRepository,
            final LicenseTemplateRepository licenseTemplateRepository
    ) {
        this.userService = userService;
        this.userLicenseClaimService = userLicenseClaimService;
        this.licenseRepository = licenseRepository;
        this.licenseTemplateRepository = licenseTemplateRepository;
    }

    @Transactional
    public IssuedLicense issueLicense(
            final UUID userUid,
            final String templateCode
    ) {
        final LicenseTemplate licenseTemplate =
                licenseTemplateRepository
                        .findByCode(templateCode)
                        .orElseThrow(ResourceNotFoundException::new);

        return issueLicense(userUid, licenseTemplate);
    }

    @Transactional
    public IssuedLicense issueLicense(
            final UUID userUid,
            final UUID templateUid
    ) {
        final LicenseTemplate licenseTemplate =
                licenseTemplateRepository
                        .findById(templateUid)
                        .orElseThrow(ResourceNotFoundException::new);

        return issueLicense(userUid, licenseTemplate);
    }

    private IssuedLicense issueLicense(
            final UUID userUid,
            final LicenseTemplate licenseTemplate
    ) {
        if (!userService.existsByUid(userUid)) {
            throw new UserNotFoundException();
        }

        userLicenseClaimService.claim(userUid, licenseTemplate.getUid());

        final License license = new License(userUid, licenseTemplate);

        final License savedLicense = licenseRepository.save(license);

        return new IssuedLicense(
                savedLicense.getUid(),
                licenseTemplate.getCode(),
                savedLicense.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Optional<ActiveLicense> findActiveLicense(final UUID userUid) {
        final Optional<License> optionalLicense = licenseRepository.findActiveLicense(userUid, Instant.now());

        if (optionalLicense.isEmpty()) {
            return Optional.empty();
        }

        final License license = optionalLicense.get();
        final LicenseTemplate template = license.getLicenseTemplate();

        return Optional.of(
                new ActiveLicense(
                        license.getUid(),
                        template.getCode(),
                        template.getValidFrom(),
                        template.getExpiresAt()
                )
        );
    }
}
