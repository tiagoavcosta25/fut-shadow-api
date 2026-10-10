package com.futshadow.api.billing;

import com.futshadow.api.billing.dto.Checkout;
import com.futshadow.api.billing.dto.CreateCheckoutRequest;
import com.futshadow.api.billing.dto.CreateCheckoutResponse;
import com.futshadow.api.common.web.ApiController;
import com.futshadow.api.security.jwt.JwtUtils;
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

    private final BillingService billingService;
    private final JwtUtils jwtUtils;

    public CheckoutController(
            final BillingService billingService,
            final JwtUtils jwtUtils
    ) {
        this.billingService = billingService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/billing/checkout")
    public ResponseEntity<CreateCheckoutResponse> checkout(
            @AuthenticationPrincipal final Jwt accessToken,
            @Valid @RequestBody final CreateCheckoutRequest request
    ) {
        final UUID userUid = jwtUtils.getUserUid(accessToken);
        final Checkout checkout = billingService.createCheckout(userUid, request.billingProduct());

        final CreateCheckoutResponse response =
                new CreateCheckoutResponse(checkout.paymentUid(), checkout.checkoutUrl());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
