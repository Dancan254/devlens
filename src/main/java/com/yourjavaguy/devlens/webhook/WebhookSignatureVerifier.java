package com.yourjavaguy.devlens.webhook;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.common.InvalidWebhookSignatureException;

@Component
public class WebhookSignatureVerifier {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PREFIX = "sha256=";

    private final WebhookProperties properties;

    public WebhookSignatureVerifier(WebhookProperties properties) {
        this.properties = properties;
    }

    public void verify(byte[] payload, String signatureHeader) {
        if (!properties.hasSecret()) {
            throw new InvalidWebhookSignatureException(
                    "No devlens.webhook.secret is configured, so no delivery can be trusted");
        }
        if (signatureHeader == null || !signatureHeader.startsWith(PREFIX)) {
            throw new InvalidWebhookSignatureException("Missing or malformed X-Hub-Signature-256 header");
        }
        var expected = (PREFIX + hexDigest(payload)).getBytes(StandardCharsets.UTF_8);
        var provided = signatureHeader.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, provided)) {
            throw new InvalidWebhookSignatureException("Signature does not match the payload");
        }
    }

    private String hexDigest(byte[] payload) {
        try {
            var mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(payload));
        }
        catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("Could not compute the webhook signature", exception);
        }
    }
}
