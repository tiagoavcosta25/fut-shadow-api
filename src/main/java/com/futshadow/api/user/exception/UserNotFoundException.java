package com.futshadow.api.user.exception;

import com.futshadow.api.common.exception.CodedException;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends CodedException {

    private static final String CODE = "USER_NOT_FOUND";
    private static final HttpStatus HTTP_STATUS = HttpStatus.NOT_FOUND;

    public UserNotFoundException() {
        super(CODE, HTTP_STATUS, "User not found");
    }
}
