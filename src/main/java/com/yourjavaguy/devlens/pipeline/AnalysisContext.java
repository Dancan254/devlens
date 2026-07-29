package com.yourjavaguy.devlens.pipeline;

import java.util.UUID;

import com.yourjavaguy.devlens.github.PullRequestSnapshot;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;
import com.yourjavaguy.devlens.inspect.StructuralFacts;
import com.yourjavaguy.devlens.report.GeneratedReport;

public class AnalysisContext {

    private final UUID analysisId;
    private final RepositoryCoordinates repository;
    private final int pullRequestNumber;

    private PullRequestSnapshot snapshot;
    private StructuralFacts structuralFacts;
    private GeneratedReport generatedReport;

    public AnalysisContext(UUID analysisId, RepositoryCoordinates repository, int pullRequestNumber) {
        this.analysisId = analysisId;
        this.repository = repository;
        this.pullRequestNumber = pullRequestNumber;
    }

    public UUID analysisId() {
        return analysisId;
    }

    public RepositoryCoordinates repository() {
        return repository;
    }

    public int pullRequestNumber() {
        return pullRequestNumber;
    }

    public PullRequestSnapshot snapshot() {
        return snapshot;
    }

    public void setSnapshot(PullRequestSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    public StructuralFacts structuralFacts() {
        return structuralFacts;
    }

    public void setStructuralFacts(StructuralFacts structuralFacts) {
        this.structuralFacts = structuralFacts;
    }

    public GeneratedReport generatedReport() {
        return generatedReport;
    }

    public void setGeneratedReport(GeneratedReport generatedReport) {
        this.generatedReport = generatedReport;
    }
}
