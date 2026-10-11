package com.futshadow.api.shared.exception;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;

public abstract class CodedException extends RuntimeException {

    private final String code;
    private final HttpStatus httpStatus;

    public CodedException(
            @NotBlank final String code,
            @NotNull final HttpStatus httpStatus,
            @NotBlank final String message
    ) {
        super(message);

        this.code = code;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return this.code;
    }

    public HttpStatus getHttpStatus() {
        return this.httpStatus;
    }
}
