package com.yourjavaguy.devlens.analysis;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.report.RiskLevel;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisPersistenceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisRepository analysisRepository;

    @Test
    void should_round_trip_every_report_column_when_an_analysis_completes() {
        var analysis = completedAnalysis();

        var saved = analysisRepository.save(analysis);
        var loaded = analysisRepository.findById(saved.getId()).orElseThrow();

        assertThat(loaded).usingRecursiveComparison().isEqualTo(analysis);
    }

    @Test
    void should_find_stranded_analyses_by_status() {
        var pending = completedAnalysis();
        pending.setStatus(AnalysisStatus.REPORTING);
        analysisRepository.save(pending);

        var stranded = analysisRepository.findByStatusIn(List.of(AnalysisStatus.REPORTING));

        assertThat(stranded).extracting(Analysis::getId).contains(pending.getId());
    }

    @Test
    void should_return_analyses_for_a_repository_newest_first() {
        var older = completedAnalysis();
        older.setRepository("Dancan254/ordering");
        older.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        var newer = completedAnalysis();
        newer.setRepository("Dancan254/ordering");
        newer.setCreatedAt(Instant.parse("2026-06-01T00:00:00Z"));
        analysisRepository.saveAll(List.of(older, newer));

        var found = analysisRepository.findByRepositoryOrderByCreatedAtDesc("Dancan254/ordering");

        assertThat(found).extracting(Analysis::getId).containsExactly(newer.getId(), older.getId());
    }

    private static Analysis completedAnalysis() {
        return Analysis.builder()
                .id(UUID.randomUUID())
                .repository("Dancan254/jobcrawler")
                .pullRequestNumber(2)
                .status(AnalysisStatus.COMPLETED)
                .title("replace MCP with Java Playwright")
                .baseSha("a".repeat(40))
                .headSha("b".repeat(40))
                .summary("Adds a chat endpoint and widens the job listing schema.")
                .deploymentRisk(RiskLevel.MEDIUM)
                .riskRationale("Entity fields changed without a migration.")
                .reportJson("{\"summary\":\"x\"}")
                .structuralFactsJson("{\"endpointChanges\":[]}")
                .coverageJson("{\"includedPaths\":[]}")
                .changedFileCount(50)
                .includedFileCount(37)
                .droppedFileCount(13)
                .estimatedPromptTokens(11800)
                .lastError(null)
                .createdAt(Instant.parse("2026-07-01T11:14:08Z"))
                .completedAt(Instant.parse("2026-07-01T11:16:08Z"))
                .build();
    }
}
