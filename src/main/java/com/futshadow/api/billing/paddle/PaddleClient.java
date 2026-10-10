package com.futshadow.api.billing.paddle;

import com.futshadow.api.billing.paddle.dto.CreatedTransaction;

import java.util.UUID;

public interface PaddleClient {

    CreatedTransaction createTransaction(
            UUID paymentUid,
            String priceId
    );
}
