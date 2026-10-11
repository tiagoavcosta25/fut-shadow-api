package com.futshadow.api.licensing.template.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateLicenseTemplateRequest(
        @NotBlank
        @Size(max = 55)
        String code,

        @NotNull
        Instant validFrom,

        @NotNull
        Instant expiresAt
) {
}
