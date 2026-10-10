package com.futshadow.api.billing.dto;

public record TransactionData(
        String id,
        Checkout checkout
) {
}
