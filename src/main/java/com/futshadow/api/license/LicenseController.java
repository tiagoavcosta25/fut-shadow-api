package com.futshadow.api.license;

import com.futshadow.api.common.web.ApiController;
import com.futshadow.api.license.dto.ManualIssueLicenseRequest;
import com.futshadow.api.license.dto.ManualIssueLicenseResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Optional;
import java.util.UUID;

@ApiController
public class LicenseController {

    private final LicenseService licenseService;

    public LicenseController(final LicenseService licenseService) {
        this.licenseService = licenseService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/license")
    public ResponseEntity<ManualIssueLicenseResponse> issueLicense(
            @Valid @RequestBody final ManualIssueLicenseRequest request
    ) {
        final License license = licenseService.issueLicense(request.userUid(), request.licenseCode());
        final ManualIssueLicenseResponse response =
                new ManualIssueLicenseResponse(
                        license.getUid(),
                        license.getLicenseTemplate().getCode(),
                        license.getCreatedAt()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
