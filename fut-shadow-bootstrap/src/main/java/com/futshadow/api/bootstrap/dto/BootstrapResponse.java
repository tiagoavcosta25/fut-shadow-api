package com.futshadow.api.bootstrap.dto;

import com.futshadow.api.licensing.api.ActiveLicense;

public record BootstrapResponse(
        boolean licensed,
        ActiveLicense license
) {}
