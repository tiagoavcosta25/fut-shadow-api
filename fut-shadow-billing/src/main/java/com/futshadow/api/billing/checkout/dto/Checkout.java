package com.futshadow.api.billing.checkout.dto;

import java.util.UUID;

public record Checkout(
        UUID paymentUid,
        String url
) {
}
