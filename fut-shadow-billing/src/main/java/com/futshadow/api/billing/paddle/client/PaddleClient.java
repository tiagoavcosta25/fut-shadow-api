package com.futshadow.api.billing.paddle.client;

import com.futshadow.api.billing.paddle.client.dto.CreatedTransaction;

import java.util.UUID;

public interface PaddleClient {

    CreatedTransaction createTransaction(
            UUID paymentUid,
            String priceId
    );
}
