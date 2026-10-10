package com.futshadow.api.billing.paddle.dto;

public record CreatedTransaction(
        String transactionId,
        String checkoutUrl
) {
}
