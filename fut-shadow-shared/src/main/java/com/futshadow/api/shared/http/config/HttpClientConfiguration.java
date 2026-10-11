package com.futshadow.api.shared.http.config;

public record HttpClientConfiguration(
    TimeoutConfiguration timeoutConfiguration,
    ConnectionPoolConfiguration connectionPoolConfiguration
) {
}
