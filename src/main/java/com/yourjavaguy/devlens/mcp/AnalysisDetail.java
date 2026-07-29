package com.yourjavaguy.devlens.mcp;

import java.util.List;
import java.util.UUID;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.analysis.dto.AnalysisResponse;
import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.report.RiskLevel;

public record AnalysisDetail(
        UUID analysisId,
        String repository,
        int pullRequestNumber,
        AnalysisStatus status,
        String title,
        String summary,
        RiskLevel deploymentRisk,
        String riskRationale,
        List<String> breakingChanges,
        List<String> endpointChanges,
        List<String> entityChanges,
        List<String> addedMigrations,
        List<String> reviewHotspots,
        String architectureDiagram,
        String coverage,
        String lastError) {

    static AnalysisDetail from(AnalysisResponse analysis) {
        return new AnalysisDetail(
                analysis.id(),
                analysis.repository(),
                analysis.pullRequestNumber(),
                analysis.status(),
                analysis.title(),
                analysis.summary(),
                analysis.deploymentRisk(),
                analysis.riskRationale(),
                analysis.breakingChanges().stream()
                        .map(change -> change.change() + " — " + change.impact())
                        .toList(),
                analysis.endpointChanges().stream().map(EndpointChange::describe).toList(),
                analysis.entityChanges().stream().map(change -> change.describe()).toList(),
                analysis.addedMigrations(),
                analysis.reviewHotspots(),
                analysis.architectureDiagram(),
                describeCoverage(analysis),
                analysis.lastError());
    }

    private static String describeCoverage(AnalysisResponse analysis) {
        var coverage = analysis.coverage();
        if (coverage.changedFileCount() == 0) {
            return "No files read yet.";
        }
        return "%d of %d changed files were read; %d were dropped to fit the token budget."
                .formatted(coverage.includedFileCount(), coverage.changedFileCount(),
                        coverage.droppedFileCount());
    }
}
