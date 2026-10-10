package com.futshadow.api.billing.paddle;

import com.futshadow.api.billing.dto.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Component
public class PaddleClientImpl implements PaddleClient {

    private final RestClient restClient;

    public PaddleClientImpl(
            final RestClient.Builder restClientBuilder,
            final PaddleProperties properties
    ) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + properties.apiKey()
                )
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE
                )
                .defaultHeader("Paddle-Version", "1")
                .build();
    }

    public CreatedTransaction createTransaction(
            final UUID paymentUid,
            final String priceId
    ) {
        requireNonNull(paymentUid);
        requireNonNull(priceId);

        final CreateTransactionRequest request =
                new CreateTransactionRequest(
                        List.of(
                                new TransactionItem(
                                        priceId,
                                        1
                                )
                        ),
                        Map.of(
                                "fut_shadow_payment_uid",
                                paymentUid.toString()
                        )
                );

        final CreateTransactionResponse response =
                restClient
                        .post()
                        .uri("/transactions")
                        .body(request)
                        .retrieve()
                        .body(CreateTransactionResponse.class);

        if (response == null || response.data() == null) {
            throw new IllegalStateException(
                    "Paddle returned an empty transaction response"
            );
        }

        final TransactionData transaction = response.data();

        if (transaction.checkout() == null
                || transaction.checkout().url() == null) {
            throw new IllegalStateException(
                    "Paddle transaction has no checkout URL"
            );
        }

        return new CreatedTransaction(
                transaction.id(),
                transaction.checkout().url()
        );
    }
}