package com.futshadow.api.identity.auth;

import com.futshadow.api.shared.web.ApiController;
import com.futshadow.api.identity.auth.dto.*;
import com.futshadow.api.identity.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

import static java.util.Objects.requireNonNull;

@ApiController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(final AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody final RegisterRequest request
    ) {
        final User user = authService.register(request);

        final RegisterResponse response = new RegisterResponse(user.getUid(), user.getEmail());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody final LoginRequest request,
            final HttpServletRequest httpRequest
    ) {
        final String userAgent = httpRequest.getHeader("User-Agent");
        final String ipAddress = httpRequest.getRemoteAddr();

        final LoginResponse response = authService.login(request, userAgent, ipAddress);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshTokenResponse> refreshToken(
            @Valid @RequestBody final RefreshTokenRequest request
    ) {
        final RefreshTokenResponse response = authService.refreshToken(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @AuthenticationPrincipal final Jwt accessToken
    ) {
        final UUID sessionUid = UUID.fromString(
                requireNonNull(accessToken.getClaimAsString("sid"))
        );

        authService.logout(sessionUid);

        return ResponseEntity.noContent().build();
    }
}
