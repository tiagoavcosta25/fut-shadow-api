package com.futshadow.api.user.dto;

import com.futshadow.api.user.UserRole;

import java.util.UUID;

public record MeResponse(
        UUID uid,
        String email,
        UserRole role
) {
}
