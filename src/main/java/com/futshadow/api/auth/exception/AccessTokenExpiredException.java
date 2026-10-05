package com.futshadow.api.auth.exception;

import com.futshadow.api.common.exception.CodedException;
import org.springframework.http.HttpStatus;

public class AccessTokenExpiredException extends CodedException {

    private static final String CODE = "AUTH_ACCESS_TOKEN_EXPIRED";
    private static final HttpStatus HTTP_STATUS = HttpStatus.UNAUTHORIZED;

    public AccessTokenExpiredException() {
        super(CODE, HTTP_STATUS, "Access token expired");
    }
}
