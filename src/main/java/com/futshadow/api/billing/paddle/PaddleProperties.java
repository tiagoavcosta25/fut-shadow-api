package com.futshadow.api.billing.paddle;

import com.futshadow.api.client.dto.HttpClientConfiguration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "clients.paddle")
public record PaddleProperties(
        String baseUrl,
        int apiVersion,
        String apiKey,
        String webhookSecret,
        String eaFc27PriceId,
        HttpClientConfiguration httpClientConfiguration
) {}