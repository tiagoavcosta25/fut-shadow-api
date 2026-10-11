package com.futshadow.api.billing.paddle.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public record CreateTransactionRequest(
        List<TransactionItem> items,

        @JsonProperty("custom_data")
        Map<String, String> customData
) {
}
