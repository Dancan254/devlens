package com.yourjavaguy.devlens.webhook;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devlens.webhook")
public record WebhookProperties(String secret, boolean publishComment, List<String> actions) {

    public WebhookProperties {
        actions = actions == null || actions.isEmpty()
                ? List.of("opened", "reopened", "synchronize")
                : List.copyOf(actions);
    }

    public boolean hasSecret() {
        return secret != null && !secret.isBlank();
    }

    public boolean handles(String action) {
        return actions.contains(action);
    }
}
