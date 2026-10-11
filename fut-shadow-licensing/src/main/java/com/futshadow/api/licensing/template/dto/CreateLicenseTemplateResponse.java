package com.futshadow.api.licensing.template.dto;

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
