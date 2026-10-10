package com.futshadow.api.billing.dto;

import java.util.UUID;

public record Checkout(
        UUID paymentUid,
        String checkoutUrl
) {
}
