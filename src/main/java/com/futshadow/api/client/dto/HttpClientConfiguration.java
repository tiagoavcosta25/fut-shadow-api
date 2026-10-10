package com.futshadow.api.client.dto;

public record HttpClientConfiguration(
    TimeoutConfiguration timeoutConfiguration,
    ConnectionPoolConfiguration connectionPoolConfiguration
) {
}
