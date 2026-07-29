package com.yourjavaguy.devlens.pipeline;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisRepository;
import com.yourjavaguy.devlens.analysis.AnalysisStatus;

@Component
class PipelineRecovery {

    private static final Logger log = LoggerFactory.getLogger(PipelineRecovery.class);
    private static final List<AnalysisStatus> RUNNING = List.of(
            AnalysisStatus.PENDING, AnalysisStatus.FETCHING, AnalysisStatus.INSPECTING,
            AnalysisStatus.REPORTING, AnalysisStatus.INDEXING, AnalysisStatus.PUBLISHING);

    private final AnalysisRepository analysisRepository;

    PipelineRecovery(AnalysisRepository analysisRepository) {
        this.analysisRepository = analysisRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    void failStrandedAnalyses() {
        var stranded = analysisRepository.findByStatusIn(RUNNING);
        if (stranded.isEmpty()) {
            return;
        }
        log.warn("Failing {} analyses stranded by a previous shutdown", stranded.size());
        stranded.forEach(analysis -> {
            analysis.setStatus(AnalysisStatus.FAILED);
            analysis.setLastError("Interrupted by application shutdown; re-run the analysis");
            analysis.setCompletedAt(Instant.now());
        });
        analysisRepository.saveAll(stranded);
    }
}
