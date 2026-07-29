package com.yourjavaguy.devlens.analysis;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.common.AnalysisNotIndexableException;
import com.yourjavaguy.devlens.memory.AnalysisMemory;
import com.yourjavaguy.devlens.memory.MemoryMatch;
import com.yourjavaguy.devlens.report.RiskLevel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReindexIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisService analysisService;

    @Autowired
    private AnalysisRepository analysisRepository;

    @Autowired
    private AnalysisMemory analysisMemory;

    @Test
    void should_make_a_never_indexed_analysis_searchable() {
        var analysis = storedAnalysis("Dancan254/reindex-one", 7,
                "Adds an idempotency key to the payment capture path.");

        analysisService.reindex(analysis.getId());

        assertThat(search("idempotency key payment capture", "Dancan254/reindex-one"))
                .extracting(MemoryMatch::analysisId)
                .contains(analysis.getId());
    }

    @Test
    void should_not_duplicate_the_document_when_re_indexed_twice() {
        var analysis = storedAnalysis("Dancan254/reindex-twice", 8,
                "Introduces a retry policy around the outbound webhook.");

        analysisService.reindex(analysis.getId());
        analysisService.reindex(analysis.getId());

        assertThat(search("retry policy outbound webhook", "Dancan254/reindex-twice"))
                .extracting(MemoryMatch::analysisId)
                .containsOnlyOnce(analysis.getId());
    }

    @Test
    void should_reject_an_analysis_that_never_completed() {
        var analysis = storedAnalysis("Dancan254/reindex-failed", 9, "Half-finished work.");
        analysis.setStatus(AnalysisStatus.FAILED);
        analysisRepository.save(analysis);

        assertThatThrownBy(() -> analysisService.reindex(analysis.getId()))
                .isInstanceOf(AnalysisNotIndexableException.class);
    }

    @Test
    void should_re_index_every_completed_analysis_in_a_repository() {
        storedAnalysis("Dancan254/reindex-bulk", 10, "Adds a caching layer to the search endpoint.");
        storedAnalysis("Dancan254/reindex-bulk", 11, "Removes the deprecated export endpoint.");

        var reindexed = analysisService.reindexRepository("Dancan254/reindex-bulk");

        assertThat(reindexed).isEqualTo(2);
    }

    @Test
    void should_skip_an_incomplete_analysis_during_a_repository_re_index() {
        storedAnalysis("Dancan254/reindex-mixed", 12, "A completed one.");
        var pending = storedAnalysis("Dancan254/reindex-mixed", 13, "A pending one.");
        pending.setStatus(AnalysisStatus.REPORTING);
        analysisRepository.save(pending);

        var reindexed = analysisService.reindexRepository("Dancan254/reindex-mixed");

        assertThat(reindexed).isEqualTo(1);
    }

    private List<MemoryMatch> search(String query, String repository) {
        return analysisMemory.search(query, repository, 5);
    }

    private Analysis storedAnalysis(String repository, int number, String summary) {
        var analysis = Analysis.builder()
                .id(UUID.randomUUID())
                .repository(repository)
                .pullRequestNumber(number)
                .status(AnalysisStatus.COMPLETED)
                .title("pull request " + number)
                .summary(summary)
                .deploymentRisk(RiskLevel.LOW)
                .reportJson("""
                        {"summary":"%s","deploymentRisk":"LOW","riskRationale":"No schema change.",
                         "breakingChanges":[],"reviewHotspots":[],"affectedModules":[]}"""
                        .formatted(summary))
                .structuralFactsJson("""
                        {"endpointChanges":[],"entityChanges":[],"addedMigrations":[],
                         "componentGraph":{"nodes":{},"edges":[]},
                         "inspectedSourceCount":1,"unparseableSourceCount":0}""")
                .createdAt(Instant.now())
                .completedAt(Instant.now())
                .build();
        return analysisRepository.save(analysis);
    }
}
