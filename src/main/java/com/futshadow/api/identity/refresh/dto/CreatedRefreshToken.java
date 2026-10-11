package com.futshadow.api.identity.refresh.dto;

import com.futshadow.api.identity.refresh.RefreshToken;

public record CreatedRefreshToken(
        RefreshToken refreshToken,
        String rawToken
) {
}
