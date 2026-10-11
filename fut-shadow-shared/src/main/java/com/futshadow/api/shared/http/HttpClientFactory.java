package com.futshadow.api.shared.http;

import com.futshadow.api.shared.http.config.ConnectionPoolConfiguration;
import com.futshadow.api.shared.http.config.HttpClientConfiguration;
import com.futshadow.api.shared.http.config.TimeoutConfiguration;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;

import static java.util.Objects.requireNonNull;

@Component
public class HttpClientFactory {

    public CloseableHttpClient build(
        final HttpClientConfiguration httpClientConfiguration
    ) {
        final HttpClientConfiguration config = requireNonNull(httpClientConfiguration);

        final TimeoutConfiguration connectConfig =
                requireNonNull(config.timeoutConfiguration());
        final ConnectionPoolConfiguration connPoolConfig =
                requireNonNull(config.connectionPoolConfiguration());

        final ConnectionConfig connectionConfig = buildConnectionConfig(connectConfig);
        final RequestConfig requestConfig = buildRequestConfig(connectConfig);
        final PoolingHttpClientConnectionManager connectionManager =
                buildConnectionManager(connectionConfig, connPoolConfig);

        return HttpClientBuilder.create()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .evictExpiredConnections()
                .evictIdleConnections(TimeValue.of(connectConfig.idleEviction()))
                .build();
    }

    private ConnectionConfig buildConnectionConfig(final TimeoutConfiguration connectConfig) {
        return ConnectionConfig.custom()
                .setConnectTimeout(Timeout.of(connectConfig.connect()))
                .setTimeToLive(TimeValue.of(connectConfig.ttl()))
                .setIdleTimeout(Timeout.of(connectConfig.idleTimeout()))
                .build();
    }

    private RequestConfig buildRequestConfig(final TimeoutConfiguration connectConfig) {
        return RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.of(connectConfig.connectionRequest()))
                .setResponseTimeout(Timeout.of(connectConfig.response()))
                .build();
    }

    private PoolingHttpClientConnectionManager buildConnectionManager(
        final ConnectionConfig connConfig,
        final ConnectionPoolConfiguration connPoolConfig
    ) {
        return PoolingHttpClientConnectionManagerBuilder.create()
                .setDefaultConnectionConfig(connConfig)
                .setMaxConnTotal(connPoolConfig.maxTotal())
                .setMaxConnPerRoute(connPoolConfig.maxPerRoute())
                .build();
    }
}
