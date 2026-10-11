package com.futshadow.api.billing.paddle.webhook.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

public record PaddleWebhookTransaction(
        String id,

        @JsonProperty("custom_data")
        Map<String, String> customData
) {
}