package com.yourjavaguy.devlens.narration.dto;

import java.util.UUID;

public record NarrationResponse(
        UUID analysisId,
        String repository,
        int pullRequestNumber,
        String script,
        int wordCount,
        String audioUrl) {
}
