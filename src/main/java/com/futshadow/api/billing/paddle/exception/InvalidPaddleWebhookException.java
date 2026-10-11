package com.futshadow.api.billing.paddle.exception;

import com.futshadow.api.common.exception.CodedException;
import org.springframework.http.HttpStatus;

public class InvalidPaddleWebhookException extends CodedException {

    private static final String CODE = "INVALID_PADDLE_WEBHOOK_EXCEPTION";
    private static final HttpStatus HTTP_STATUS = HttpStatus.UNAUTHORIZED;

    public InvalidPaddleWebhookException() {
        super(CODE, HTTP_STATUS, "Malformed Paddle webhook signature");
    }
}
