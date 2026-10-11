package com.futshadow.api.licensing.license.dto;

import java.time.Instant;
import java.util.UUID;

public record LicenseLookupResponse(
        UUID uid,
        String code,
        Instant validFrom,
        Instant expiresAt
) {}
