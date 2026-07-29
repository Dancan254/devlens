package com.yourjavaguy.devlens.narration;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.analysis.Analysis;
import com.yourjavaguy.devlens.analysis.AnalysisRepository;
import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.common.AnalysisNotIndexableException;
import com.yourjavaguy.devlens.common.NarrationUnavailableException;
import com.yourjavaguy.devlens.report.RiskLevel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NarrationIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private NarrationService narrationService;

    @Autowired
    private AnalysisRepository analysisRepository;

    @Test
    void should_write_a_script_from_the_stored_analysis() {
        var analysis = completedAnalysis();

        var narration = narrationService.narrate(analysis.getId(), false);

        assertThat(narration.script()).isNotBlank();
    }

    @Test
    void should_count_the_words_so_a_script_can_be_checked_against_its_budget() {
        var analysis = completedAnalysis();

        var narration = narrationService.narrate(analysis.getId(), false);

        assertThat(narration.wordCount()).isPositive();
    }

    @Test
    void should_not_offer_an_audio_url_when_audio_was_not_requested() {
        var analysis = completedAnalysis();

        var narration = narrationService.narrate(analysis.getId(), false);

        assertThat(narration.audioUrl()).isNull();
    }

    @Test
    void should_refuse_audio_when_no_speech_model_is_configured() {
        var analysis = completedAnalysis();

        assertThatThrownBy(() -> narrationService.narrate(analysis.getId(), true))
                .isInstanceOf(NarrationUnavailableException.class);
    }

    @Test
    void should_refuse_to_narrate_an_analysis_that_never_completed() {
        var analysis = completedAnalysis();
        analysis.setStatus(AnalysisStatus.FAILED);
        analysisRepository.save(analysis);

        assertThatThrownBy(() -> narrationService.narrate(analysis.getId(), false))
                .isInstanceOf(AnalysisNotIndexableException.class);
    }

    @Test
    void should_report_that_no_narration_exists_yet() {
        var analysis = completedAnalysis();

        assertThatThrownBy(() -> narrationService.find(analysis.getId()))
                .isInstanceOf(NarrationUnavailableException.class);
    }

    @Test
    void should_return_the_stored_script_once_generated() {
        var analysis = completedAnalysis();
        narrationService.narrate(analysis.getId(), false);

        var found = narrationService.find(analysis.getId());

        assertThat(found.script()).isNotBlank();
    }

    private Analysis completedAnalysis() {
        return analysisRepository.save(Analysis.builder()
                .id(UUID.randomUUID())
                .repository("Dancan254/narrated")
                .pullRequestNumber(4)
                .status(AnalysisStatus.COMPLETED)
                .title("add a idempotency key to payment capture")
                .summary("Adds an idempotency key so a retried capture cannot double charge.")
                .deploymentRisk(RiskLevel.MEDIUM)
                .reportJson("""
                        {"summary":"Adds an idempotency key so a retried capture cannot double charge.",
                         "deploymentRisk":"MEDIUM","riskRationale":"Changes the payment path.",
                         "breakingChanges":[],"reviewHotspots":[],"affectedModules":[]}""")
                .structuralFactsJson("""
                        {"endpointChanges":[],"entityChanges":[],"addedMigrations":[],
                         "componentGraph":{"nodes":{},"edges":[]},
                         "inspectedSourceCount":1,"unparseableSourceCount":0}""")
                .createdAt(Instant.now())
                .completedAt(Instant.now())
                .build());
    }
}
