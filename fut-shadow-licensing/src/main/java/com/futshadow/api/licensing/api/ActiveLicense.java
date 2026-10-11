package com.futshadow.api.licensing.api;

import java.time.Instant;
import java.util.UUID;

public record ActiveLicense(
        UUID uid,
        String templateCode,
        Instant validFrom,
        Instant expiresAt
) {}
