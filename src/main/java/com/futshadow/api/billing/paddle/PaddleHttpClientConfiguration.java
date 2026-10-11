package com.futshadow.api.billing.paddle;

import com.futshadow.api.client.HttpClientFactory;
import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class PaddleHttpClientConfiguration extends HttpClientFactory {

    private final HttpClientFactory httpClientFactory;

    public PaddleHttpClientConfiguration(final HttpClientFactory httpClientFactory) {
        this.httpClientFactory = httpClientFactory;
    }

    @Bean(name = "paddleHttpClient", destroyMethod = "close")
    public CloseableHttpClient paddleHttpClient(final PaddleProperties properties) {
        return httpClientFactory.build(properties.httpClientConfiguration());
    }

    @Bean(name = "paddleRestClient")
    public RestClient paddleRestClient(
            @Qualifier("paddleHttpClient") final HttpClient httpClient,
            final PaddleProperties properties
    ) {
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(new HttpComponentsClientHttpRequestFactory(httpClient))
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + properties.apiKey()
                )
                .defaultHeader(
                        "Paddle-Version",
                        String.valueOf(properties.apiVersion())
                )
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE
                )
                .build();
    }
}
