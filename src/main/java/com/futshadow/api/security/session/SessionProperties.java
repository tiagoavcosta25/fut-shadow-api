package com.futshadow.api.security.session;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "security.session")
public record SessionProperties(Duration expiration) {
}
