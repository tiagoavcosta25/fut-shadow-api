package com.futshadow.api.session.dto;

import com.futshadow.api.session.RefreshToken;

public record CreatedRefreshToken(
        RefreshToken refreshToken,
        String rawToken
) {
}
