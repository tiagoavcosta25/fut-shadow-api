package com.futshadow.api.identity.user;

import com.futshadow.api.shared.web.ApiController;
import com.futshadow.api.security.jwt.JwtUtils;
import com.futshadow.api.identity.user.dto.MeResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.UUID;

@ApiController
public class UserController {

    private final UserService userService;
    private final JwtUtils jwtUtils;

    public UserController(
            final UserService userService,
            final JwtUtils jwtUtils
    ) {
        this.userService = userService;
        this.jwtUtils = jwtUtils;
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(@AuthenticationPrincipal final Jwt accessToken) {
        final UUID uid = jwtUtils.getUserUid(accessToken);
        final UserRole role = UserRole.valueOf(jwtUtils.getUserRole(accessToken));
        final User user = userService.findByUid(uid);
        final MeResponse response = new MeResponse(user.getUid(), user.getEmail(), role);

        return ResponseEntity.ok(response);
    }
}
