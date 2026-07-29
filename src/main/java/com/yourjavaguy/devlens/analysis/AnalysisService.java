package com.yourjavaguy.devlens.analysis;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yourjavaguy.devlens.analysis.dto.AnalysisResponse;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;
import com.yourjavaguy.devlens.analysis.dto.CoverageResponse;
import com.yourjavaguy.devlens.common.AnalysisNotFoundException;
import com.yourjavaguy.devlens.common.AnalysisNotIndexableException;
import com.yourjavaguy.devlens.diagram.MermaidRenderer;
import com.yourjavaguy.devlens.memory.AnalysisMemory;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;
import com.yourjavaguy.devlens.inspect.StructuralFacts;
import com.yourjavaguy.devlens.pipeline.PipelineOrchestrator;
import com.yourjavaguy.devlens.report.AnalysisReport;
import com.yourjavaguy.devlens.report.PromptCoverage;

import tools.jackson.databind.json.JsonMapper;

@Service
public class AnalysisService {

    private final AnalysisRepository analysisRepository;
    private final PipelineOrchestrator orchestrator;
    private final JsonMapper jsonMapper;
    private final MermaidRenderer mermaidRenderer;
    private final AnalysisMemory analysisMemory;

    public AnalysisService(AnalysisRepository analysisRepository, PipelineOrchestrator orchestrator,
            JsonMapper jsonMapper, MermaidRenderer mermaidRenderer, AnalysisMemory analysisMemory) {
        this.analysisMemory = analysisMemory;
        this.analysisRepository = analysisRepository;
        this.orchestrator = orchestrator;
        this.jsonMapper = jsonMapper;
        this.mermaidRenderer = mermaidRenderer;
    }

    // Deliberately not @Transactional: the row must be committed before the pipeline thread reads it.
    public AnalysisResponse start(AnalyzePullRequestRequest request) {
        var coordinates = RepositoryCoordinates.parse(request.repository());
        var analysis = Analysis.builder()
                .id(UUID.randomUUID())
                .repository(coordinates.fullName())
                .pullRequestNumber(request.pullRequestNumber())
                .publishComment(request.publishComment())
                .headSha(request.headSha())
                .status(AnalysisStatus.PENDING)
                .createdAt(Instant.now())
                .build();
        var saved = analysisRepository.save(analysis);
        orchestrator.startAsync(saved.getId());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public boolean isAlreadyAnalysed(String repository, int pullRequestNumber, String headSha) {
        if (headSha == null || headSha.isBlank()) {
            return false;
        }
        return analysisRepository
                .findByRepositoryAndPullRequestNumberAndHeadSha(
                        RepositoryCoordinates.parse(repository).fullName(), pullRequestNumber, headSha)
                .stream()
                .anyMatch(analysis -> analysis.getStatus() != AnalysisStatus.FAILED);
    }

    @Transactional
    public AnalysisResponse reindex(UUID id) {
        var analysis = analysisRepository.findById(id).orElseThrow(() -> new AnalysisNotFoundException(id));
        reindex(analysis);
        return toResponse(analysis);
    }

    @Transactional
    public int reindexRepository(String repository) {
        var analyses = analysisRepository.findByRepositoryOrderByCreatedAtDesc(
                RepositoryCoordinates.parse(repository).fullName());
        var reindexed = 0;
        for (var analysis : analyses) {
            if (analysis.getStatus() == AnalysisStatus.COMPLETED) {
                reindex(analysis);
                reindexed++;
            }
        }
        return reindexed;
    }

    private void reindex(Analysis analysis) {
        if (analysis.getStatus() != AnalysisStatus.COMPLETED) {
            throw new AnalysisNotIndexableException(analysis.getId(), String.valueOf(analysis.getStatus()));
        }
        var report = readJson(analysis.getReportJson(), AnalysisReport.class);
        var facts = readJson(analysis.getStructuralFactsJson(), StructuralFacts.class);
        if (report == null || facts == null) {
            throw new AnalysisNotIndexableException(analysis.getId(), "missing its stored report");
        }
        analysisMemory.index(analysis.getId(), analysis.getRepository(), analysis.getPullRequestNumber(),
                analysis.getTitle(), facts, report);
    }

    @Transactional(readOnly = true)
    public AnalysisResponse findById(UUID id) {
        return analysisRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new AnalysisNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<AnalysisResponse> findByRepository(String repository) {
        return analysisRepository.findByRepositoryOrderByCreatedAtDesc(
                        RepositoryCoordinates.parse(repository).fullName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private AnalysisResponse toResponse(Analysis analysis) {
        var report = readJson(analysis.getReportJson(), AnalysisReport.class);
        var facts = readJson(analysis.getStructuralFactsJson(), StructuralFacts.class);
        var coverage = readJson(analysis.getCoverageJson(), PromptCoverage.class);
        return new AnalysisResponse(
                analysis.getId(),
                analysis.getRepository(),
                analysis.getPullRequestNumber(),
                analysis.getStatus(),
                analysis.getTitle(),
                analysis.getBaseSha(),
                analysis.getHeadSha(),
                analysis.getSummary(),
                analysis.getDeploymentRisk(),
                analysis.getRiskRationale(),
                report == null ? List.of() : report.breakingChanges(),
                report == null ? List.of() : report.reviewHotspots(),
                report == null ? List.of() : report.affectedModules(),
                facts == null ? List.of() : facts.endpointChanges(),
                facts == null ? List.of() : facts.entityChanges(),
                facts == null ? List.of() : facts.addedMigrations(),
                facts == null ? "" : mermaidRenderer.render(facts.componentGraph()),
                new CoverageResponse(
                        analysis.getChangedFileCount(),
                        analysis.getIncludedFileCount(),
                        analysis.getDroppedFileCount(),
                        analysis.getEstimatedPromptTokens(),
                        coverage == null ? List.of() : coverage.droppedPaths(),
                        coverage == null ? List.of() : coverage.truncatedPaths()),
                analysis.getCommentUrl(),
                analysis.getWarnings(),
                analysis.getLastError(),
                analysis.getCreatedAt(),
                analysis.getCompletedAt());
    }

    private <T> T readJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        return jsonMapper.readValue(json, type);
    }
}
