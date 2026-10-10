package com.futshadow.api.billing.paddle.dto;

import com.futshadow.api.billing.dto.Checkout;

public record TransactionData(
        String id,
        Checkout checkout
) {
}
