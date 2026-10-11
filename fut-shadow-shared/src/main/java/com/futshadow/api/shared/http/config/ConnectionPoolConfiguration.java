package com.futshadow.api.shared.http.config;

public record ConnectionPoolConfiguration(
        int maxTotal, // max size of pool
        int maxPerRoute // max size of pool for host/route
) {
}
