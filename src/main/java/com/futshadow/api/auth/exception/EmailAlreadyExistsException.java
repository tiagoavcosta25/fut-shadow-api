package com.futshadow.api.auth.exception;

import com.futshadow.api.common.exception.CodedException;

public class EmailAlreadyExistsException extends CodedException {

    private static final String CODE = "AUTH_EMAIL_ALREADY_EXISTS";

    public EmailAlreadyExistsException() {
        super(CODE, "Email already exists");
    }
}
