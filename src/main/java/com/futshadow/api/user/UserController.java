package com.futshadow.api.user;

import com.futshadow.api.common.web.ApiController;
import com.futshadow.api.user.dto.MeResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Objects;
import java.util.UUID;

@ApiController
public class UserController {

    private final UserService userService;

    public UserController(final UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(@AuthenticationPrincipal final Jwt jwt) {
        final UUID uid = UUID.fromString(
                Objects.requireNonNull(jwt.getSubject())
        );

        final User user = userService.findByUid(uid);
        final MeResponse response = new MeResponse(user.getUid(), user.getEmail());

        return ResponseEntity.ok(response);
    }
}
