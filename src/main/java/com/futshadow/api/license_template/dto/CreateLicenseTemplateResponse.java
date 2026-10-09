package com.futshadow.api.license_template.dto;

import java.time.Instant;
import java.util.UUID;

public record CreateLicenseTemplateResponse(
        UUID uuid,
        String code,
        Instant validFrom,
        Instant expiresAt,
        Instant createdAt
) {
}
