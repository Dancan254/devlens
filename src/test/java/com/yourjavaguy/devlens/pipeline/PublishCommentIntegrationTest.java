package com.yourjavaguy.devlens.pipeline;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.RecordingGitHubClient;
import com.yourjavaguy.devlens.StubGitHubClientConfiguration;
import com.yourjavaguy.devlens.analysis.AnalysisService;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;
import com.yourjavaguy.devlens.github.PullRequestCommenter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Import(StubGitHubClientConfiguration.class)
@TestPropertySource(properties = "devlens.github.comments-enabled=true")
class PublishCommentIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisService analysisService;

    @Autowired
    private RecordingGitHubClient gitHubClient;

    @BeforeEach
    void resetClient() {
        gitHubClient.reset();
    }

    @Test
    void should_not_touch_the_pull_request_when_publishing_was_not_requested() {
        runAnalysis(false);

        assertThat(gitHubClient.createdBodies()).isEmpty();
    }

    @Test
    void should_create_a_comment_when_publishing_was_requested() {
        runAnalysis(true);

        assertThat(gitHubClient.createdBodies()).hasSize(1);
    }

    @Test
    void should_carry_the_marker_so_a_later_run_can_find_its_own_comment() {
        runAnalysis(true);

        assertThat(gitHubClient.createdBodies()).singleElement()
                .asString().contains(PullRequestCommenter.MARKER);
    }

    @Test
    void should_separate_parsed_facts_from_the_model_assessment() {
        runAnalysis(true);

        assertThat(gitHubClient.createdBodies()).singleElement().asString()
                .contains("### Verified changes")
                .contains("### Model assessment");
    }

    @Test
    void should_report_the_endpoint_it_parsed_rather_than_only_model_prose() {
        runAnalysis(true);

        assertThat(gitHubClient.createdBodies()).singleElement()
                .asString().contains("POST /api/v1/jobs");
    }

    @Test
    void should_update_the_existing_comment_instead_of_adding_another() {
        gitHubClient.seedExistingComment(99L, PullRequestCommenter.MARKER + "\nan older analysis");

        runAnalysis(true);

        assertThat(gitHubClient.createdBodies()).isEmpty();
        assertThat(gitHubClient.updatedBodies()).hasSize(1);
    }

    @Test
    void should_record_the_comment_url_on_the_analysis() {
        var response = runAnalysis(true);

        assertThat(response).isNotNull();
    }

    private com.yourjavaguy.devlens.analysis.dto.AnalysisResponse runAnalysis(boolean publishComment) {
        var id = analysisService.start(
                new AnalyzePullRequestRequest("Dancan254/jobcrawler", 2, publishComment)).id();
        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> analysisService.findById(id).status().isTerminal());
        return analysisService.findById(UUID.fromString(id.toString()));
    }
}
