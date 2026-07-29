package com.yourjavaguy.devlens.webhook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.yourjavaguy.devlens.analysis.AnalysisService;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;

import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping("/api/v1/webhooks/github")
class GitHubWebhookController {

    private static final Logger log = LoggerFactory.getLogger(GitHubWebhookController.class);
    private static final String PULL_REQUEST_EVENT = "pull_request";

    private final WebhookSignatureVerifier signatureVerifier;
    private final WebhookProperties properties;
    private final AnalysisService analysisService;
    private final JsonMapper jsonMapper;

    GitHubWebhookController(WebhookSignatureVerifier signatureVerifier, WebhookProperties properties,
            AnalysisService analysisService, JsonMapper jsonMapper) {
        this.signatureVerifier = signatureVerifier;
        this.properties = properties;
        this.analysisService = analysisService;
        this.jsonMapper = jsonMapper;
    }

    @PostMapping
    ResponseEntity<Void> receive(
            @RequestHeader(name = "X-GitHub-Event", required = false) String event,
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody byte[] payload) {
        signatureVerifier.verify(payload, signature);

        if (!PULL_REQUEST_EVENT.equals(event)) {
            return ResponseEntity.noContent().build();
        }
        var pullRequestEvent = jsonMapper.readValue(payload, PullRequestEvent.class);
        if (!properties.handles(pullRequestEvent.action()) || !pullRequestEvent.isAnalysable()) {
            return ResponseEntity.noContent().build();
        }

        var repository = pullRequestEvent.repository().fullName();
        var number = pullRequestEvent.pullRequest().number();
        var headSha = pullRequestEvent.pullRequest().headSha();

        if (analysisService.isAlreadyAnalysed(repository, number, headSha)) {
            log.info("Skipping {} on {}#{}: {} is already analysed",
                    pullRequestEvent.action(), repository, number, headSha);
            return ResponseEntity.noContent().build();
        }

        var started = analysisService.start(
                new AnalyzePullRequestRequest(repository, number, properties.publishComment(), headSha));
        log.info("Webhook {} on {}#{} started analysis {}",
                pullRequestEvent.action(), repository, number, started.id());
        return ResponseEntity.accepted().build();
    }
}
