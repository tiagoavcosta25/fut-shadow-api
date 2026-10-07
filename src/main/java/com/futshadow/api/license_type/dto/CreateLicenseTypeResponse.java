package com.futshadow.api.license_type.dto;

import com.futshadow.api.license_type.ClaimPolicy;

import java.time.Instant;
import java.util.UUID;

public record CreateLicenseTypeResponse(
        UUID uuid,
        String code,
        ClaimPolicy claimPolicy,
        Instant createdAt
) {
}
