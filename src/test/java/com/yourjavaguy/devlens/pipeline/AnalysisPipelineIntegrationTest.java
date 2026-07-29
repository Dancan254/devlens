package com.yourjavaguy.devlens.pipeline;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.RecordingGitHubClient;
import com.yourjavaguy.devlens.StubGitHubClientConfiguration;
import com.yourjavaguy.devlens.analysis.AnalysisService;
import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.analysis.dto.AnalysisResponse;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;
import com.yourjavaguy.devlens.inspect.EndpointChangeKind;
import com.yourjavaguy.devlens.report.RiskLevel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Import(StubGitHubClientConfiguration.class)
class AnalysisPipelineIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisService analysisService;

    @Autowired
    private RecordingGitHubClient gitHubClient;

    @Test
    void should_reach_a_terminal_state_when_an_analysis_is_started() {
        var id = startAnalysis();

        var completed = awaitTerminal(id);

        assertThat(completed.status()).isEqualTo(AnalysisStatus.COMPLETED);
    }

    @Test
    void should_detect_the_endpoint_added_between_base_and_head() {
        var id = startAnalysis();

        var completed = awaitTerminal(id);

        assertThat(completed.endpointChanges())
                .filteredOn(change -> change.kind() == EndpointChangeKind.ADDED)
                .extracting(change -> change.httpMethod() + " " + change.path())
                .containsExactly("POST /api/v1/jobs");
    }

    @Test
    void should_persist_the_model_summary_when_the_analysis_completes() {
        var id = startAnalysis();

        var completed = awaitTerminal(id);

        assertThat(completed.deploymentRisk()).isEqualTo(RiskLevel.MEDIUM);
    }

    @Test
    void should_record_which_files_reached_the_model() {
        var id = startAnalysis();

        var completed = awaitTerminal(id);

        assertThat(completed.coverage().includedFileCount()).isEqualTo(1);
    }

    private UUID startAnalysis() {
        return analysisService.start(new AnalyzePullRequestRequest("Dancan254/jobcrawler", 2)).id();
    }

    private AnalysisResponse awaitTerminal(UUID id) {
        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> analysisService.findById(id).status().isTerminal());
        return analysisService.findById(id);
    }

    @Test
    void should_not_publish_a_comment_when_the_global_kill_switch_is_off_even_if_requested() {
        gitHubClient.reset();
        var id = analysisService.start(
                new AnalyzePullRequestRequest("Dancan254/jobcrawler", 2, true)).id();

        awaitTerminal(id);

        assertThat(gitHubClient.createdBodies()).isEmpty();
        assertThat(gitHubClient.updatedBodies()).isEmpty();
    }
}
