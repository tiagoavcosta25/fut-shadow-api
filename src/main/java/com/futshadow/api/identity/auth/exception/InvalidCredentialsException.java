package com.futshadow.api.identity.auth.exception;

import com.futshadow.api.shared.exception.CodedException;
import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends CodedException {

    private final static String CODE = "AUTH_INVALID_CREDENTIALS";
    private static final HttpStatus HTTP_STATUS = HttpStatus.UNAUTHORIZED;

    public InvalidCredentialsException() {
        super(CODE, HTTP_STATUS, "Invalid credentials");
    }
}
