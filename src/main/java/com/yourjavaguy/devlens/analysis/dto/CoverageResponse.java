package com.yourjavaguy.devlens.analysis.dto;

import java.util.List;

public record CoverageResponse(
        int changedFileCount,
        int includedFileCount,
        int droppedFileCount,
        int estimatedPromptTokens,
        List<String> droppedPaths,
        List<String> truncatedPaths) {
}
