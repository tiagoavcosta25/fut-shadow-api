package com.futshadow.api.billing.paddle;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class PaddleClientConfiguration {

    @Bean(name = "paddleExecutor", destroyMethod = "shutdown")
    public ExecutorService paddleExecutor() {
        return Executors.newFixedThreadPool(10);
    }

    public HttpClient paddleHttpClient(
            final PaddleProperties properties,
            @Qualifier("paddleExecutor") final ExecutorService executor
    ) {
        return HttpClient.newBuilder()
                .executor(executor)
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .version(HttpClient.Version.HTTP_2)
                .build();
    }

    public RestClient paddleRestClient() {
        RestClient restClient = new RestClient.Builder().

        return null;
    }
}
