package com.futshadow.api.licensing.api;

import java.util.UUID;

public record LicenseTemplateRef(
        UUID uid,
        String code
) {}
