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
    private final boolean publishRequested;

    private PullRequestSnapshot snapshot;
    private StructuralFacts structuralFacts;
    private GeneratedReport generatedReport;
    private String commentUrl;

    public AnalysisContext(UUID analysisId, RepositoryCoordinates repository, int pullRequestNumber,
            boolean publishRequested) {
        this.analysisId = analysisId;
        this.repository = repository;
        this.pullRequestNumber = pullRequestNumber;
        this.publishRequested = publishRequested;
    }

    public boolean isPublishRequested() {
        return publishRequested;
    }

    public String commentUrl() {
        return commentUrl;
    }

    public void setCommentUrl(String commentUrl) {
        this.commentUrl = commentUrl;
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
