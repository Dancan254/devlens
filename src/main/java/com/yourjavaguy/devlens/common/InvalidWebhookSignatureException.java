package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class InvalidWebhookSignatureException extends DevLensException {

    public InvalidWebhookSignatureException(String message) {
        super(HttpStatus.UNAUTHORIZED, "Invalid Webhook Signature", message);
    }
}
