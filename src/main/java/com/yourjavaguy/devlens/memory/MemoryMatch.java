package com.yourjavaguy.devlens.memory;

import java.util.UUID;

public record MemoryMatch(
        UUID analysisId,
        String repository,
        int pullRequestNumber,
        String title,
        String excerpt,
        double score) {
}
