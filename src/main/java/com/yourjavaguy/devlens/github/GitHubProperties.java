package com.yourjavaguy.devlens.github;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devlens.github")
public record GitHubProperties(
        String baseUrl,
        String token,
        String apiVersion,
        Duration timeout,
        int maxChangedFiles,
        boolean commentsEnabled,
        int maxArchiveEntries,
        long maxArchiveBytes) {

    public GitHubProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.github.com";
        }
        if (apiVersion == null || apiVersion.isBlank()) {
            apiVersion = "2022-11-28";
        }
        if (timeout == null) {
            timeout = Duration.ofSeconds(30);
        }
        if (maxChangedFiles <= 0) {
            maxChangedFiles = 300;
        }
        if (maxArchiveEntries <= 0) {
            maxArchiveEntries = 20_000;
        }
        if (maxArchiveBytes <= 0) {
            maxArchiveBytes = 64L * 1024 * 1024;
        }
    }

    public boolean hasToken() {
        return token != null && !token.isBlank();
    }
}
