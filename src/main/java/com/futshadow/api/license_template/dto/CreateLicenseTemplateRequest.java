package com.futshadow.api.license_template.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateLicenseTemplateRequest(
        @NotBlank
        @Size(max = 55)
        String code,

        @NotNull
        @Size(max = 55)
        String licenseTypeCode,

        @NotNull
        Instant validFrom,

        @NotNull
        Instant expiresAt
) {
}
