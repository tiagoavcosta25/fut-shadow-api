package com.futshadow.api.billing.checkout.dto;

import java.util.UUID;

public record CreateCheckoutResponse(
        UUID paymentUid,
        String checkoutUrl
) {
}
