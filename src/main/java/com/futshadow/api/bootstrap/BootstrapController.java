package com.futshadow.api.bootstrap;

import com.futshadow.api.bootstrap.dto.BootstrapResponse;
import com.futshadow.api.shared.web.ApiController;
import com.futshadow.api.security.jwt.JwtUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.UUID;

@ApiController
public class BootstrapController {

    private final BootstrapService bootstrapService;
    private final JwtUtils jwtUtils;

    public BootstrapController(
            final BootstrapService bootstrapService,
            final JwtUtils jwtUtils
    ) {
        this.bootstrapService = bootstrapService;
        this.jwtUtils = jwtUtils;
    }

    @GetMapping("/bootstrap")
    public ResponseEntity<BootstrapResponse> bootstrap(
            @AuthenticationPrincipal final Jwt accessToken
    ) {
        final UUID userUid = jwtUtils.getUserUid(accessToken);
        final BootstrapResponse response = bootstrapService.bootstrap(userUid);

        return ResponseEntity.ok(response);
    }
}
