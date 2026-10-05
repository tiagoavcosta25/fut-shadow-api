package com.futshadow.api.auth.dto;

import java.util.UUID;

public record LoginResponse(
        UUID uid,
        String email,
        String accessToken
) {
}
