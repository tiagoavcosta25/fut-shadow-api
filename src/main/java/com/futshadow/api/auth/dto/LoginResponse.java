package com.futshadow.api.auth.dto;

import java.util.UUID;

public record LoginResponse(
        UUID userUid,
        String email,
        String accessToken,
        String refreshToken
) {
}
