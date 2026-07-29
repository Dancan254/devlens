package com.yourjavaguy.devlens.report;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devlens.report")
public record ReportProperties(int maxPromptTokens, int maxPatchLinesPerFile) {

    public ReportProperties {
        if (maxPromptTokens <= 0) {
            maxPromptTokens = 12000;
        }
        if (maxPatchLinesPerFile <= 0) {
            maxPatchLinesPerFile = 400;
        }
    }
}
