package com.futshadow.api.security.jwt;

import java.util.UUID;

public record AccessTokenSubject(
        UUID userUid,
        UUID sessionUid,
        String role
) {}
