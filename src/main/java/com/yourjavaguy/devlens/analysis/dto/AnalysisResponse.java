package com.yourjavaguy.devlens.analysis.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EntityChange;
import com.yourjavaguy.devlens.report.BreakingChange;
import com.yourjavaguy.devlens.report.RiskLevel;

public record AnalysisResponse(
        UUID id,
        String repository,
        int pullRequestNumber,
        AnalysisStatus status,
        String title,
        String baseSha,
        String headSha,
        String summary,
        RiskLevel deploymentRisk,
        String riskRationale,
        List<BreakingChange> breakingChanges,
        List<String> reviewHotspots,
        List<String> affectedModules,
        List<EndpointChange> endpointChanges,
        List<EntityChange> entityChanges,
        List<String> addedMigrations,
        String architectureDiagram,
        CoverageResponse coverage,
        String commentUrl,
        String warnings,
        String lastError,
        Instant createdAt,
        Instant completedAt) {
}
