package com.futshadow.api.ea_persona.exception;

import com.futshadow.api.common.exception.CodedException;
import org.springframework.http.HttpStatus;

public class EaPersonaAlreadyLinkedException extends CodedException {

    private static final String CODE = "EA_PERSONA_ALREADY_LINKED";
    private static final HttpStatus HTTP_STATUS = HttpStatus.CONFLICT;

    public EaPersonaAlreadyLinkedException() {
        super(CODE, HTTP_STATUS, "EA Persona already linked to another account");
    }
}
