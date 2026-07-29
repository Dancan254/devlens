package com.yourjavaguy.devlens.report;

import java.util.List;

public record PromptCoverage(
        List<String> includedPaths,
        List<String> droppedPaths,
        List<String> truncatedPaths,
        int estimatedTokens,
        int budgetTokens) {

    public boolean isComplete() {
        return droppedPaths.isEmpty() && truncatedPaths.isEmpty();
    }

    public String describe() {
        if (isComplete()) {
            return "All %d changed files were sent to the model in full.".formatted(includedPaths.size());
        }
        return "%d of %d changed files were sent to the model; %d were dropped and %d truncated to fit the %d token budget."
                .formatted(includedPaths.size(), includedPaths.size() + droppedPaths.size(),
                        droppedPaths.size(), truncatedPaths.size(), budgetTokens);
    }
}
