package com.futshadow.api.identity.refresh;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "identity.refresh-token")
public record RefreshTokenProperties(Duration expiration) {
}
