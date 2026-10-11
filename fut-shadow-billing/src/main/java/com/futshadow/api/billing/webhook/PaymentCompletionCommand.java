package com.futshadow.api.billing.webhook;

import java.util.UUID;

public record PaymentCompletionCommand(
        String eventId,
        String transactionId,
        UUID paymentUid
) {}
