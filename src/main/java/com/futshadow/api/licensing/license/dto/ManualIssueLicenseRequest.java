package com.futshadow.api.licensing.license.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ManualIssueLicenseRequest(
        @NotNull
        UUID userUid,

        @NotBlank
        @Size(max = 55)
        String licenseCode
) {
}
