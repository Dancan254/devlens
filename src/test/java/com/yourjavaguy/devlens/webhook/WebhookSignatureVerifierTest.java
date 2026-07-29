package com.yourjavaguy.devlens.webhook;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

import com.yourjavaguy.devlens.common.InvalidWebhookSignatureException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookSignatureVerifierTest {

    private static final String SECRET = "a-shared-webhook-secret";
    private static final byte[] PAYLOAD = """
            {"action":"opened","pull_request":{"number":2}}
            """.getBytes(StandardCharsets.UTF_8);

    private final WebhookSignatureVerifier verifier =
            new WebhookSignatureVerifier(new WebhookProperties(SECRET, true, List.of()));

    @Test
    void should_accept_a_payload_signed_with_the_shared_secret() {
        assertThatCode(() -> verifier.verify(PAYLOAD, sign(PAYLOAD, SECRET)))
                .doesNotThrowAnyException();
    }

    @Test
    void should_reject_a_payload_that_was_tampered_with_after_signing() {
        var signature = sign(PAYLOAD, SECRET);
        var tampered = """
                {"action":"opened","pull_request":{"number":999}}
                """.getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> verifier.verify(tampered, signature))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }

    @Test
    void should_reject_a_signature_produced_with_a_different_secret() {
        var signature = sign(PAYLOAD, "an-attackers-secret");

        assertThatThrownBy(() -> verifier.verify(PAYLOAD, signature))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }

    @Test
    void should_reject_a_delivery_that_carries_no_signature_header() {
        assertThatThrownBy(() -> verifier.verify(PAYLOAD, null))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }

    @Test
    void should_reject_a_signature_that_omits_the_algorithm_prefix() {
        var bare = sign(PAYLOAD, SECRET).substring("sha256=".length());

        assertThatThrownBy(() -> verifier.verify(PAYLOAD, bare))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }

    @Test
    void should_refuse_every_delivery_when_no_secret_is_configured() {
        var unconfigured = new WebhookSignatureVerifier(new WebhookProperties("  ", true, List.of()));

        assertThatThrownBy(() -> unconfigured.verify(PAYLOAD, sign(PAYLOAD, SECRET)))
                .isInstanceOf(InvalidWebhookSignatureException.class);
    }

    @Test
    void should_handle_the_default_actions_when_none_are_configured() {
        var properties = new WebhookProperties(SECRET, true, List.of());

        assertThatCode(() -> {
            if (!properties.handles("opened") || !properties.handles("synchronize")
                    || properties.handles("closed")) {
                throw new AssertionError("default action set is wrong");
            }
        }).doesNotThrowAnyException();
    }

    private static String sign(byte[] payload, String secret) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "sha256=" + HexFormat.of().formatHex(mac.doFinal(payload));
        }
        catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
