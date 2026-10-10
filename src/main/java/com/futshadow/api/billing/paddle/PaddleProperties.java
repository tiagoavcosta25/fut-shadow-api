package com.futshadow.api.billing.paddle;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "billing.paddle")
public record PaddleProperties(
        String baseUrl,
        String apiKey,
        String webhookSecret,
        String eaFc27PriceId
) {
}
