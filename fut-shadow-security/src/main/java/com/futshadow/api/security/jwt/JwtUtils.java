package com.futshadow.api.security.jwt;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static java.util.Objects.requireNonNull;
import static java.util.UUID.fromString;

@Component
public class JwtUtils {

    public UUID getUserUid(final Jwt accessToken) {
        return fromString(requireNonNull(accessToken.getSubject()));
    }

    public String getUserRole(final Jwt accessToken) {
        return requireNonNull(accessToken.getClaim("role"));
    }
}
