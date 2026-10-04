package com.futshadow.api.common.exception;

import jakarta.validation.constraints.NotBlank;

public abstract class CodedException extends RuntimeException {

    private final String code;

    public CodedException(@NotBlank final String code, @NotBlank final String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return this.code;
    }
}
