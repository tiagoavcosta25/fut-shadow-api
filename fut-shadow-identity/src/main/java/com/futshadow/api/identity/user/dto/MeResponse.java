package com.futshadow.api.identity.user.dto;

import com.futshadow.api.identity.user.UserRole;

import java.util.UUID;

public record MeResponse(
        UUID uid,
        String email,
        UserRole role
) {
}
