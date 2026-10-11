package com.futshadow.api.licensing.api;

import java.time.Instant;
import java.util.UUID;

public record IssuedLicense(
        UUID uid,
        String templateCode,
        Instant createdAt
) {}
