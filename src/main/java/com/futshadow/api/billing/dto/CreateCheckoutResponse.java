package com.futshadow.api.billing.dto;

import java.util.UUID;

public record CreateCheckoutResponse(
        UUID paymentUid,
        String checkoutUrl
) {
}
