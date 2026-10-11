package com.futshadow.api.identity.auth.exception;

import com.futshadow.api.shared.exception.CodedException;
import org.springframework.http.HttpStatus;

public class EmailAlreadyExistsException extends CodedException {

    private static final String CODE = "AUTH_EMAIL_ALREADY_EXISTS";
    private static final HttpStatus HTTP_STATUS = HttpStatus.CONFLICT;

    public EmailAlreadyExistsException() {
        super(CODE, HTTP_STATUS, "Email already exists");
    }
}
