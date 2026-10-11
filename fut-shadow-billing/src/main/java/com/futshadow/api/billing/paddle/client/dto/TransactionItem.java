package com.futshadow.api.billing.paddle.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TransactionItem(
        @JsonProperty("price_id")
        String priceId,

        int quantity
) {
}
