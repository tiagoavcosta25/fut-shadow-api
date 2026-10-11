package com.futshadow.api.billing.paddle.webhook.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PaddleWebhookEvent(
        @JsonProperty("event_id")
        String eventId,

        @JsonProperty("event_type")
        String eventType,

        PaddleWebhookTransaction data
) {
}