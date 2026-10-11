package com.futshadow.api.licensing.template;

import com.futshadow.api.licensing.template.dto.LicenseTemplateDetails;
import com.futshadow.api.shared.web.ApiController;
import com.futshadow.api.licensing.template.dto.CreateLicenseTemplateRequest;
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
public class LicenseTemplateController {

    private final LicenseTemplateService licenseTemplateService;

    public LicenseTemplateController(final LicenseTemplateService licenseTemplateService) {
        this.licenseTemplateService = licenseTemplateService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/license-template")
    public ResponseEntity<LicenseTemplateDetails> createLicenseTemplate(
            @AuthenticationPrincipal final Jwt jwt,
            @Valid @RequestBody final CreateLicenseTemplateRequest request
    ) {
        final UUID userUid = UUID.fromString(Objects.requireNonNull(jwt.getSubject()));
        final LicenseTemplateDetails templateDetails = licenseTemplateService.createLicenseTemplate(userUid, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(templateDetails);
    }
}
