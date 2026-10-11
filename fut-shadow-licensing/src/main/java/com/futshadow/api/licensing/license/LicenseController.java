package com.futshadow.api.licensing.license;

import com.futshadow.api.licensing.api.IssuedLicense;
import com.futshadow.api.shared.web.ApiController;
import com.futshadow.api.licensing.license.dto.ManualIssueLicenseRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@ApiController
public class LicenseController {

    private final LicenseService licenseService;

    public LicenseController(final LicenseService licenseService) {
        this.licenseService = licenseService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/license")
    public ResponseEntity<IssuedLicense> issueLicense(
            @Valid @RequestBody final ManualIssueLicenseRequest request
    ) {
        final IssuedLicense issuedLicense = licenseService.issueLicense(request.userUid(), request.licenseCode());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(issuedLicense);
    }
}
