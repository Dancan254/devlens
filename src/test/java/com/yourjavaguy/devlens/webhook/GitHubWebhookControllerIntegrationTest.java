package com.yourjavaguy.devlens.webhook;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.StubGitHubClientConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

@Import(StubGitHubClientConfiguration.class)
@TestPropertySource(properties = {
        "devlens.webhook.secret=integration-test-secret",
        "devlens.webhook.publish-comment=false"
})
class GitHubWebhookControllerIntegrationTest extends BaseIntegrationTest {

    private static final String SECRET = "integration-test-secret";
    private static final String OPENED = """
            {"action":"opened","pull_request":{"number":2,"state":"open","draft":false},\
            "repository":{"full_name":"Dancan254/jobcrawler"}}""";

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void should_accept_a_correctly_signed_pull_request_event() {
        var response = post(OPENED, sign(OPENED, SECRET), "pull_request");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    }

    @Test
    void should_reject_a_delivery_whose_signature_does_not_match() {
        var response = post(OPENED, sign(OPENED, "wrong-secret"), "pull_request");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_reject_a_delivery_with_no_signature_at_all() {
        var response = post(OPENED, null, "pull_request");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_ignore_an_event_type_it_does_not_handle() {
        var body = "{\"zen\":\"Design for failure.\"}";

        var response = post(body, sign(body, SECRET), "ping");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void should_ignore_a_pull_request_action_it_does_not_handle() {
        var closed = OPENED.replace("\"opened\"", "\"closed\"");

        var response = post(closed, sign(closed, SECRET), "pull_request");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void should_ignore_a_draft_pull_request() {
        var draft = OPENED.replace("\"draft\":false", "\"draft\":true");

        var response = post(draft, sign(draft, SECRET), "pull_request");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    private org.springframework.http.ResponseEntity<Void> post(String body, String signature, String event) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-GitHub-Event", event);
        if (signature != null) {
            headers.add("X-Hub-Signature-256", signature);
        }
        return restTemplate.exchange("/api/v1/webhooks/github", HttpMethod.POST,
                new HttpEntity<>(body, headers), Void.class);
    }

    private static String sign(String payload, String secret) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "sha256=" + HexFormat.of()
                    .formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        }
        catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
