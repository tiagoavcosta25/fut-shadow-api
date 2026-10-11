package com.futshadow.api.billing.paddle.webhook;

import com.futshadow.api.billing.paddle.config.PaddleProperties;
import com.futshadow.api.billing.paddle.webhook.exception.InvalidPaddleWebhookException;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

import static java.util.Objects.requireNonNull;

@Component
public class PaddleWebhookVerifier {

    private static final long TIMESTAMP_TOLERANCE_SECONDS = 5;

    private final PaddleProperties properties;

    public PaddleWebhookVerifier(final PaddleProperties properties) {
        this.properties = properties;
    }

    public void verify(
            final String rawBody,
            final String signatureHeader
    ) {
        requireNonNull(rawBody);
        requireNonNull(signatureHeader);

        final SignatureData signatureData = parseSignature(signatureHeader);

        validateTimestamp(signatureData.timestamp());

        final String signedPayload =
                signatureData.timestamp() + ":" + rawBody;

        final byte[] expectedSignature =
                hmacSha256(
                        signedPayload,
                        properties.webhookSecret()
                );

        final byte[] receivedSignature;

        try {
            receivedSignature =
                    HexFormat.of().parseHex(signatureData.signature());
        } catch (IllegalArgumentException e) {
            throw new InvalidPaddleWebhookException();
        }

        if (!MessageDigest.isEqual(
                expectedSignature,
                receivedSignature
        )) {
            throw new InvalidPaddleWebhookException();
        }
    }

    private SignatureData parseSignature(final String header) {
        String timestamp = null;
        String signature = null;

        for (String part : header.split(";")) {
            final String[] pair = part.split("=", 2);

            if (pair.length != 2) {
                continue;
            }

            switch (pair[0]) {
                case "ts" -> timestamp = pair[1];
                case "h1" -> signature = pair[1];
            }
        }

        if (timestamp == null || signature == null) {
            throw new InvalidPaddleWebhookException();
        }

        return new SignatureData(timestamp, signature);
    }

    private void validateTimestamp(final String timestamp) {
        final long eventTimestamp;

        try {
            eventTimestamp = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            throw new InvalidPaddleWebhookException();
        }

        final long now = Instant.now().getEpochSecond();

        if (Math.abs(now - eventTimestamp) > TIMESTAMP_TOLERANCE_SECONDS) {
            throw new InvalidPaddleWebhookException();
        }
    }

    private byte[] hmacSha256(
            final String payload,
            final String secret
    ) {
        try {
            final Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(
                    new SecretKeySpec(
                            secret.getBytes(StandardCharsets.UTF_8),
                            "HmacSHA256"
                    )
            );

            return mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Unable to calculate Paddle webhook signature",
                    e
            );
        }
    }

    private record SignatureData(
            String timestamp,
            String signature
    ) {}
}