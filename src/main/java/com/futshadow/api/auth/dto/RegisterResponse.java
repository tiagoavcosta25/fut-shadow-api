package com.futshadow.api.auth.dto;

import java.util.UUID;

public record RegisterResponse(
        UUID uid,
        String email
) {
}
