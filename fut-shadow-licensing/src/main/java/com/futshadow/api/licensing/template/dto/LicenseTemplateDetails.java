package com.futshadow.api.licensing.template.dto;

import java.time.Instant;
import java.util.UUID;

public record LicenseTemplateDetails(
        UUID uid,
        String code,
        UUID createdByUserUid,
        Instant validFrom,
        Instant expiresAt,
        Instant createdAt
) {}
