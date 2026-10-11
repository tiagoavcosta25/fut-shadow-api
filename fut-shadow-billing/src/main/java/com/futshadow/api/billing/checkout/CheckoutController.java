package com.futshadow.api.billing.checkout;

import com.futshadow.api.billing.checkout.dto.Checkout;
import com.futshadow.api.billing.checkout.dto.CreateCheckoutRequest;
import com.futshadow.api.billing.checkout.dto.CreateCheckoutResponse;
import com.futshadow.api.security.jwt.JwtUtils;
import com.futshadow.api.shared.web.ApiController;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@ApiController
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final JwtUtils jwtUtils;

    public CheckoutController(
            final CheckoutService checkoutService,
            final JwtUtils jwtUtils
    ) {
        this.checkoutService = checkoutService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/billing/checkout")
    public ResponseEntity<CreateCheckoutResponse> checkout(
            @AuthenticationPrincipal final Jwt accessToken,
            @Valid @RequestBody final CreateCheckoutRequest request
    ) {
        final UUID userUid = jwtUtils.getUserUid(accessToken);
        final Checkout checkout = checkoutService.createCheckout(userUid, request.billingProduct());

        final CreateCheckoutResponse response =
                new CreateCheckoutResponse(checkout.paymentUid(), checkout.url());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
