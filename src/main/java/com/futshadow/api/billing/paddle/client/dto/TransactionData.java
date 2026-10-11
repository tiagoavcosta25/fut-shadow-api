package com.futshadow.api.billing.paddle.client.dto;

import com.futshadow.api.billing.checkout.dto.Checkout;

public record TransactionData(
        String id,
        Checkout checkout
) {
}
