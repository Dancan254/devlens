package com.yourjavaguy.devlens.pipeline;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.RecordingGitHubClient;
import com.yourjavaguy.devlens.analysis.AnalysisService;
import com.yourjavaguy.devlens.analysis.AnalysisStatus;
import com.yourjavaguy.devlens.analysis.dto.AnalysisResponse;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;
import com.yourjavaguy.devlens.github.CommentBody;
import com.yourjavaguy.devlens.github.IssueComment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Publishing and indexing happen after the report exists and cost a model call to produce. A failure
 * in either must not throw that away.
 */
@Import(SideEffectFailureIntegrationTest.RefusingGitHub.class)
@TestPropertySource(properties = "devlens.github.comments-enabled=true")
class SideEffectFailureIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisService analysisService;

    @Test
    void should_still_complete_when_publishing_the_comment_fails() {
        var analysis = runWithPublishing();

        assertThat(analysis.status()).isEqualTo(AnalysisStatus.COMPLETED);
    }

    @Test
    void should_keep_the_report_when_publishing_the_comment_fails() {
        var analysis = runWithPublishing();

        assertThat(analysis.summary()).isNotBlank();
    }

    @Test
    void should_keep_the_parsed_facts_when_publishing_the_comment_fails() {
        var analysis = runWithPublishing();

        assertThat(analysis.endpointChanges()).isNotEmpty();
    }

    @Test
    void should_record_the_failure_as_a_warning_rather_than_hiding_it() {
        var analysis = runWithPublishing();

        assertThat(analysis.warnings()).contains("PUBLISHING");
    }

    @Test
    void should_not_report_a_comment_url_that_was_never_created() {
        var analysis = runWithPublishing();

        assertThat(analysis.commentUrl()).isNull();
    }

    private AnalysisResponse runWithPublishing() {
        var id = analysisService.start(
                new AnalyzePullRequestRequest("Dancan254/jobcrawler", 2, true)).id();
        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> analysisService.findById(id).status().isTerminal());
        return analysisService.findById(UUID.fromString(id.toString()));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RefusingGitHub {

        @Bean
        @Primary
        RecordingGitHubClient refusingGitHubClient() {
            return new RecordingGitHubClient() {
                @Override
                public List<IssueComment> listIssueComments(String owner, String repo, int number,
                        int perPage, int page) {
                    return List.of();
                }

                @Override
                public IssueComment createIssueComment(String owner, String repo, int number,
                        CommentBody body) {
                    throw new org.springframework.web.client.HttpClientErrorException(
                            org.springframework.http.HttpStatus.FORBIDDEN, "Resource not accessible");
                }

                @Override
                public String getRawFile(URI uri) {
                    return super.getRawFile(uri);
                }
            };
        }
    }
}
