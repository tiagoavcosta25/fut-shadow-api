package com.futshadow.api.identity.session;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "identity.session")
public record SessionProperties(Duration expiration) {
}
