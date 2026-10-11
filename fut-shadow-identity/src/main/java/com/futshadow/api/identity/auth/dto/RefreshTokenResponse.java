package com.futshadow.api.identity.auth.dto;

import java.util.UUID;

public record RefreshTokenResponse(
        UUID userUid,
        String accessToken,
        String refreshToken
) {
}
