package com.futshadow.api.billing.paddle;

import com.futshadow.api.billing.paddle.dto.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Component
public class PaddleClientImpl implements PaddleClient {

    private final RestClient paddleRestClient;

    public PaddleClientImpl(@Qualifier("paddleRestClient") final RestClient paddleRestClient) {
        this.paddleRestClient = paddleRestClient;
    }

    public CreatedTransaction createTransaction(
            final UUID paymentUid,
            final String priceId
    ) {
        requireNonNull(paymentUid);
        requireNonNull(priceId);

        final CreateTransactionRequest request = new CreateTransactionRequest(
                List.of(new TransactionItem(priceId, 1)),
                Map.of("fut_shadow_payment_uid", paymentUid.toString())
        );

        final CreateTransactionResponse response =
                paddleRestClient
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

        if (transaction.id() == null || transaction.checkout() == null || transaction.checkout().checkoutUrl() == null) {
            throw new IllegalStateException(
                    "Paddle returned an invalid transaction response"
            );
        }

        return new CreatedTransaction(
                transaction.id(),
                transaction.checkout().checkoutUrl()
        );
    }
}