package com.futshadow.api.licensing.api;

import com.futshadow.api.licensing.license.LicenseService;
import com.futshadow.api.licensing.template.LicenseTemplateService;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class LicensingFacade {

    private final LicenseService licenseService;
    private final LicenseTemplateService licenseTemplateService;

    public LicensingFacade(
            final LicenseService licenseService,
            final LicenseTemplateService licenseTemplateService
    ) {
        this.licenseService = licenseService;
        this.licenseTemplateService = licenseTemplateService;
    }

    public Optional<ActiveLicense> findActiveLicense(
            final UUID userUid
    ) {
        return licenseService.findActiveLicense(userUid);
    }

    public LicenseTemplateRef findTemplate(final String code) {
        return licenseTemplateService.findTemplateRefByCode(code);
    }

    public IssuedLicense issueLicense(
            final UUID userUid,
            final UUID templateUid
    ) {
        return licenseService.issueLicense(userUid, templateUid);
    }

    public IssuedLicense issueLicense(
            final UUID userUid,
            final String templateCode
    ) {
        return licenseService.issueLicense(userUid, templateCode);
    }
}
