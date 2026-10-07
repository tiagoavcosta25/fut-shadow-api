package com.futshadow.api.license_type.dto;

import com.futshadow.api.license_type.ClaimPolicy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateLicenseTypeRequest(
        @NotBlank
        @Size(max = 55)
        String code,

        @NotNull
        ClaimPolicy claimPolicy
) {
}
