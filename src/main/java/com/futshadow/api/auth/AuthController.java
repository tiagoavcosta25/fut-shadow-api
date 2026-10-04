package com.futshadow.api.auth;

import com.futshadow.api.auth.dto.LoginRequest;
import com.futshadow.api.auth.dto.LoginResponse;
import com.futshadow.api.auth.dto.RegisterRequest;
import com.futshadow.api.auth.dto.RegisterResponse;
import com.futshadow.api.common.web.ApiController;
import com.futshadow.api.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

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
            @Valid @RequestBody final LoginRequest request
    ) {
        final User user = authService.login(request);

        final LoginResponse response = new LoginResponse(user.getUid(), user.getEmail());

        return ResponseEntity.ok(response);
    }
}
