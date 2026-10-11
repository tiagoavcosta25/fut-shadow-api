package com.futshadow.api.bootstrap.dto;

import com.futshadow.api.licensing.license.dto.LicenseLookupResponse;

public record BootstrapResponse(
        boolean licensed,
        LicenseLookupResponse license
) {}
