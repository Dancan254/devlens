package com.yourjavaguy.devlens.pipeline;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Service;

import com.yourjavaguy.devlens.analysis.Analysis;
import com.yourjavaguy.devlens.analysis.AnalysisRepository;
import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.common.AnalysisNotFoundException;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PipelineOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(PipelineOrchestrator.class);
    private static final int MAX_ERROR_LENGTH = 1024;

    private final AnalysisRepository analysisRepository;
    private final List<PipelineStage> stages;
    private final AsyncTaskExecutor taskExecutor;
    private final ObservationRegistry observationRegistry;
    private final MeterRegistry meterRegistry;
    private final JsonMapper jsonMapper;
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    public PipelineOrchestrator(AnalysisRepository analysisRepository, List<PipelineStage> stages,
            AsyncTaskExecutor taskExecutor, ObservationRegistry observationRegistry,
            MeterRegistry meterRegistry, JsonMapper jsonMapper) {
        this.analysisRepository = analysisRepository;
        this.stages = stages.stream()
                .sorted(Comparator.comparingInt(stage -> stage.status().ordinal()))
                .toList();
        this.taskExecutor = taskExecutor;
        this.observationRegistry = observationRegistry;
        this.meterRegistry = meterRegistry;
        this.jsonMapper = jsonMapper;
    }

    public void startAsync(UUID analysisId) {
        if (!inFlight.add(analysisId)) {
            log.info("Analysis {} is already running", analysisId);
            return;
        }
        taskExecutor.execute(() -> {
            try {
                run(analysisId);
            }
            finally {
                inFlight.remove(analysisId);
            }
        });
    }

    private void run(UUID analysisId) {
        var found = analysisRepository.findById(analysisId);
        if (found.isEmpty()) {
            log.error("Analysis {} disappeared before the pipeline could start", analysisId);
            return;
        }
        var analysis = found.get();
        var context = new AnalysisContext(analysisId,
                RepositoryCoordinates.parse(analysis.getRepository()), analysis.getPullRequestNumber(),
                analysis.isPublishComment());

        Observation.createNotStarted("devlens.pipeline", observationRegistry)
                .lowCardinalityKeyValue("repository", analysis.getRepository())
                .observe(() -> {
                    var warnings = new java.util.ArrayList<String>();
                    try {
                        for (var stage : stages) {
                            markRunning(analysisId, stage.status());
                            if (stage.isRequired()) {
                                runStage(stage, context, analysis.getRepository());
                                continue;
                            }
                            try {
                                runStage(stage, context, analysis.getRepository());
                            }
                            catch (RuntimeException exception) {
                                // The report already exists and cost a model call; a side effect
                                // failing must not discard it.
                                log.warn("Optional stage {} failed for analysis {}",
                                        stage.status(), analysisId, exception);
                                warnings.add("%s failed: %s".formatted(stage.status(), exception.getMessage()));
                                meterRegistry.counter("devlens.stage.skipped",
                                        "stage", stage.status().name().toLowerCase(java.util.Locale.ROOT))
                                        .increment();
                            }
                        }
                        complete(analysisId, context, warnings);
                    }
                    catch (RuntimeException exception) {
                        fail(analysisId, exception);
                    }
                });
    }

    private void runStage(PipelineStage stage, AnalysisContext context, String repository) {
        Observation.createNotStarted("devlens.stage", observationRegistry)
                .lowCardinalityKeyValue("stage", stage.status().name().toLowerCase(java.util.Locale.ROOT))
                .lowCardinalityKeyValue("repository", repository)
                .observe(() -> stage.run(context));
    }

    private void markRunning(UUID analysisId, AnalysisStatus status) {
        var analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));
        analysis.setStatus(status);
        analysisRepository.save(analysis);
    }

    private void complete(UUID analysisId, AnalysisContext context, java.util.List<String> warnings) {
        var analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));
        var snapshot = context.snapshot();
        var generated = context.generatedReport();
        var report = generated.report();
        var coverage = generated.coverage();

        analysis.setTitle(snapshot.title());
        analysis.setBaseSha(snapshot.baseSha());
        analysis.setHeadSha(snapshot.headSha());
        analysis.setSummary(report.summary());
        analysis.setDeploymentRisk(report.deploymentRisk());
        analysis.setRiskRationale(report.riskRationale());
        analysis.setReportJson(jsonMapper.writeValueAsString(report));
        analysis.setStructuralFactsJson(jsonMapper.writeValueAsString(context.structuralFacts()));
        analysis.setCoverageJson(jsonMapper.writeValueAsString(coverage));
        analysis.setChangedFileCount(snapshot.totalChangedFiles());
        analysis.setIncludedFileCount(coverage.includedPaths().size());
        analysis.setDroppedFileCount(coverage.droppedPaths().size());
        analysis.setEstimatedPromptTokens(coverage.estimatedTokens());
        analysis.setCommentUrl(context.commentUrl());
        analysis.setStatus(AnalysisStatus.COMPLETED);
        analysis.setWarnings(warnings.isEmpty() ? null : String.join("\n", warnings));
        analysis.setLastError(null);
        analysis.setCompletedAt(Instant.now());
        analysisRepository.save(analysis);

        meterRegistry.summary("devlens.prompt.tokens").record(coverage.estimatedTokens());
        meterRegistry.summary("devlens.files.dropped").record(coverage.droppedPaths().size());
        log.info("Analysis {} completed: {} of {} files sent, {} estimated tokens",
                analysisId, coverage.includedPaths().size(), snapshot.totalChangedFiles(),
                coverage.estimatedTokens());
    }

    private void fail(UUID analysisId, RuntimeException exception) {
        log.error("Analysis {} failed", analysisId, exception);
        analysisRepository.findById(analysisId).ifPresent(analysis -> {
            analysis.setStatus(AnalysisStatus.FAILED);
            analysis.setLastError(truncate(exception.getMessage() == null
                    ? exception.getClass().getSimpleName()
                    : exception.getMessage()));
            analysis.setCompletedAt(Instant.now());
            analysisRepository.save(analysis);
        });
        meterRegistry.counter("devlens.analysis.failed").increment();
    }

    private static String truncate(String message) {
        return message.length() <= MAX_ERROR_LENGTH ? message : message.substring(0, MAX_ERROR_LENGTH);
    }
}
