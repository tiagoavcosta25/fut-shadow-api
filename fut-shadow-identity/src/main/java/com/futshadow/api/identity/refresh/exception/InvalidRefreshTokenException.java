package com.futshadow.api.identity.refresh.exception;

import com.futshadow.api.shared.exception.CodedException;
import org.springframework.http.HttpStatus;

public class InvalidRefreshTokenException extends CodedException {

    private static final String CODE = "AUTH_INVALID_REFRESH_TOKEN";
    private static final HttpStatus HTTP_STATUS = HttpStatus.UNAUTHORIZED;

    public InvalidRefreshTokenException() {
        super(CODE, HTTP_STATUS, "Invalid refresh token");
    }
}
