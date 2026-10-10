package com.futshadow.api.billing.dto;

public record CreatedTransaction(
        String transactionId,
        String checkoutUrl
) {
}
