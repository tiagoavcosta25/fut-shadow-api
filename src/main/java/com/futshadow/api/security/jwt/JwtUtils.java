package com.futshadow.api.security.jwt;

import com.futshadow.api.user.UserRole;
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

    public UserRole getUserRole(final Jwt accessToken) {
        return UserRole.valueOf(requireNonNull(accessToken.getClaim("role")));
    }
}
