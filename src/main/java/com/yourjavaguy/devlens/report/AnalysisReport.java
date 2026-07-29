package com.yourjavaguy.devlens.report;

import java.util.List;

public record AnalysisReport(
        String summary,
        RiskLevel deploymentRisk,
        String riskRationale,
        List<BreakingChange> breakingChanges,
        List<String> reviewHotspots,
        List<String> affectedModules) {

    public AnalysisReport {
        breakingChanges = breakingChanges == null ? List.of() : List.copyOf(breakingChanges);
        reviewHotspots = reviewHotspots == null ? List.of() : List.copyOf(reviewHotspots);
        affectedModules = affectedModules == null ? List.of() : List.copyOf(affectedModules);
    }
}
