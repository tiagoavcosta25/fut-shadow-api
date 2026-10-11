package com.futshadow.api.bootstrap;

import com.futshadow.api.bootstrap.dto.BootstrapResponse;
import com.futshadow.api.licensing.api.ActiveLicense;
import com.futshadow.api.licensing.api.LicensingFacade;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class BootstrapService {

    private final LicensingFacade licensingFacade;

    public BootstrapService(
            final LicensingFacade licensingFacade
    ) {
        this.licensingFacade = licensingFacade;
    }

    public BootstrapResponse bootstrap(final UUID userUid) {
        final Optional<ActiveLicense> optionalActiveLicense = licensingFacade.findActiveLicense(userUid);

        if (optionalActiveLicense.isEmpty()) {
            return new BootstrapResponse(
                    false,
                    null
            );
        }

        final ActiveLicense activeLicense = optionalActiveLicense.get();

        return new BootstrapResponse(true, activeLicense);
    }
}
