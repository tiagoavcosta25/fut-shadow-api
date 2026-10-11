package com.futshadow.api.bootstrap;

import com.futshadow.api.bootstrap.dto.BootstrapResponse;
import com.futshadow.api.licensing.license.License;
import com.futshadow.api.licensing.license.LicenseService;
import com.futshadow.api.licensing.license.dto.LicenseLookupResponse;
import com.futshadow.api.licensing.template.LicenseTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class BootstrapService {

    private final LicenseService licenseService;

    public BootstrapService(
            final LicenseService licenseService
    ) {
        this.licenseService = licenseService;
    }

    public BootstrapResponse bootstrap(final UUID userUid) {
        final Optional<License> license = licenseService.findActiveLicense(userUid);

        if (license.isEmpty()) {
            return new BootstrapResponse(
                    false,
                    null
            );
        }

        final License existingLicense = license.get();
        final LicenseTemplate licenseTemplate = existingLicense.getLicenseTemplate();

        return new BootstrapResponse(
                true,
                new LicenseLookupResponse(
                        existingLicense.getUid(),
                        licenseTemplate.getCode(),
                        licenseTemplate.getValidFrom(),
                        licenseTemplate.getExpiresAt()
                )
        );
    }
}
