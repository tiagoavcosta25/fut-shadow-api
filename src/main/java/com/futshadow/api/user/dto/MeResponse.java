package com.futshadow.api.user.dto;

import java.util.UUID;

public record MeResponse(
        UUID uid,
        String email
) {
}
