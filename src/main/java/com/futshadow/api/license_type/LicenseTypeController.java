package com.futshadow.api.license_type;

import com.futshadow.api.common.web.ApiController;
import com.futshadow.api.license_type.dto.CreateLicenseTypeRequest;
import com.futshadow.api.license_type.dto.CreateLicenseTypeResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Objects;
import java.util.UUID;

@ApiController
public class LicenseTypeController {

    private final LicenseTypeService licenseTypeService;

    public LicenseTypeController(final LicenseTypeService licenseTypeService) {
        this.licenseTypeService = licenseTypeService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/license-type")
    public ResponseEntity<CreateLicenseTypeResponse> createLicenseType(
            @AuthenticationPrincipal final Jwt jwt,
            @Valid @RequestBody final CreateLicenseTypeRequest request
    ) {
        final UUID userUid = UUID.fromString(Objects.requireNonNull(jwt.getSubject()));
        final LicenseType licenseType = licenseTypeService.createLicenseType(userUid, request);
        final CreateLicenseTypeResponse response =
                new CreateLicenseTypeResponse(
                        licenseType.getUid(),
                        licenseType.getCode(),
                        licenseType.getClaimPolicy(),
                        licenseType.getCreatedAt()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
