package com.futshadow.api.billing.paddle.webhook;

import com.futshadow.api.billing.paddle.webhook.dto.PaddleWebhookEvent;
import com.futshadow.api.billing.paddle.webhook.dto.PaddleWebhookTransaction;
import com.futshadow.api.billing.webhook.PaymentCompletionCommand;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Component
public class PaddleWebhookAdapter {

    public PaymentCompletionCommand mapToWebhookEvent(final PaddleWebhookEvent paddleWebhookEvent) {
        final String eventId = requireNonNull(paddleWebhookEvent.eventId());

        final PaddleWebhookTransaction transaction = requireNonNull(paddleWebhookEvent.data());

        final String transactionId = requireNonNull(transaction.id());

        final Map<String, String> customData = requireNonNull(transaction.customData());
        final String paymentUidRaw = requireNonNull(customData.get("fut_shadow_payment_uid"));

        final UUID paymentUid;

        try {
            paymentUid = UUID.fromString(paymentUidRaw);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Invalid FUT Shadow payment UID in Paddle webhook",
                    e
            );
        }

        return new PaymentCompletionCommand(eventId, transactionId, paymentUid);
    }
}
