package com.futshadow.api.billing.paddle.webhook;

import com.futshadow.api.billing.paddle.webhook.dto.PaddleWebhookEvent;
import com.futshadow.api.billing.webhook.PaymentCompletionService;
import com.futshadow.api.billing.webhook.PaymentCompletionCommand;
import com.futshadow.api.shared.web.ApiController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import tools.jackson.core.exc.JacksonIOException;
import tools.jackson.databind.ObjectMapper;

@ApiController
public class PaddleWebhookController {

    private final PaddleWebhookVerifier webhookVerifier;
    private final ObjectMapper objectMapper;
    private final PaymentCompletionService paymentCompletionService;
    private final PaddleWebhookAdapter paddleWebhookAdapter;

    public PaddleWebhookController(
            final PaddleWebhookVerifier webhookVerifier,
            final ObjectMapper objectMapper,
            final PaymentCompletionService paymentCompletionService,
            final PaddleWebhookAdapter paddleWebhookAdapter
    ) {
        this.webhookVerifier = webhookVerifier;
        this.objectMapper = objectMapper;
        this.paymentCompletionService = paymentCompletionService;
        this.paddleWebhookAdapter = paddleWebhookAdapter;
    }

    @PostMapping("/billing/paddle/webhook")
    public ResponseEntity<Void> webhook(
            @RequestHeader("Paddle-Signature") final String signature,
            @RequestBody final String rawBody
    ) {
        webhookVerifier.verify(rawBody, signature);

        final PaddleWebhookEvent paddleWebhookEvent = parseEvent(rawBody);

        if (!"transaction.completed".equals(paddleWebhookEvent.eventType())) {
            return ResponseEntity.ok().build();
        }

        final PaymentCompletionCommand paymentCompletionCommand = paddleWebhookAdapter.mapToWebhookEvent(paddleWebhookEvent);
        paymentCompletionService.complete(paymentCompletionCommand);

        return ResponseEntity.ok().build();
    }

    private PaddleWebhookEvent parseEvent(final String rawBody) {
        try {
            return objectMapper.readValue(
                    rawBody,
                    PaddleWebhookEvent.class
            );
        } catch (JacksonIOException e) {
            throw new IllegalArgumentException(
                    "Invalid Paddle webhook payload",
                    e
            );
        }
    }
}