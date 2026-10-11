package com.futshadow.api.shared.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends CodedException {

    private static final String CODE = "RESOURCE_NOT_FOUND";
    private static final HttpStatus HTTP_STATUS = HttpStatus.NOT_FOUND;

    public ResourceNotFoundException() {
        super(CODE, HTTP_STATUS, "Resource not found");
    }
}
