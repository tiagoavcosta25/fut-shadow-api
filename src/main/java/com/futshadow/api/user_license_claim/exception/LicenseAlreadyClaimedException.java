package com.futshadow.api.user_license_claim.exception;

import com.futshadow.api.common.exception.CodedException;
import org.springframework.http.HttpStatus;

public class LicenseAlreadyClaimedException extends CodedException {

    private static final String CODE = "LICENSE_ALREADY_CLAIMED";
    private static final HttpStatus HTTP_STATUS = HttpStatus.CONFLICT;

    public LicenseAlreadyClaimedException() {
        super(CODE, HTTP_STATUS, "Specific license already claimed for the user");
    }
}
