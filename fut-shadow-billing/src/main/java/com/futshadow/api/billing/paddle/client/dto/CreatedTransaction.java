package com.futshadow.api.billing.paddle.client.dto;

public record CreatedTransaction(
        String transactionId,
        String checkoutUrl
) {
}
