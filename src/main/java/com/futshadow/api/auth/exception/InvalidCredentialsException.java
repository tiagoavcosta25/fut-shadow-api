package com.futshadow.api.auth.exception;

import com.futshadow.api.common.exception.CodedException;

public class InvalidCredentialsException extends CodedException {

    private final static String CODE = "AUTH_INVALID_CREDENTIALS";

    public InvalidCredentialsException() {
        super(CODE, "Invalid credentials");
    }
}
