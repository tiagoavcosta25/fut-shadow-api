package com.futshadow.api.licensing.license.dto;

import java.time.Instant;
import java.util.UUID;

public record ManualIssueLicenseResponse(
        UUID uid,
        String licenseCode,
        Instant createdAt
) {
}
