package com.yourjavaguy.devlens.memory;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.github.PullRequestSnapshot;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;
import com.yourjavaguy.devlens.inspect.ComponentGraph;
import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EndpointChangeKind;
import com.yourjavaguy.devlens.inspect.StructuralFacts;
import com.yourjavaguy.devlens.report.AnalysisReport;
import com.yourjavaguy.devlens.report.RiskLevel;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisMemoryIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisMemory analysisMemory;

    @Test
    void should_return_the_indexed_analysis_when_searching_for_its_subject() {
        var authenticationId = index("Dancan254/alpha", 11, "add token refresh",
                "Reworks authentication so tokens refresh before expiry.", "POST", "/auth/refresh");
        index("Dancan254/alpha", 12, "tune the crawler",
                "Adjusts crawler concurrency and retry backoff.", "GET", "/crawl/status");

        var matches = analysisMemory.search("authentication token refresh", null, 5);

        assertThat(matches).first().extracting(MemoryMatch::analysisId).isEqualTo(authenticationId);
    }

    @Test
    void should_restrict_results_to_one_repository_when_a_filter_is_given() {
        index("Dancan254/beta", 21, "caching layer", "Adds a Redis caching layer.", "GET", "/cache");
        index("Dancan254/gamma", 22, "caching layer", "Adds a Redis caching layer.", "GET", "/cache");

        var matches = analysisMemory.search("caching layer", "Dancan254/beta", 5);

        assertThat(matches).extracting(MemoryMatch::repository).containsOnly("Dancan254/beta");
    }

    @Test
    void should_carry_the_pull_request_number_so_results_can_be_cited() {
        index("Dancan254/delta", 33, "widen the schema", "Widens the job listing schema.", "PUT", "/jobs");

        var matches = analysisMemory.search("widen the job listing schema", "Dancan254/delta", 5);

        assertThat(matches).first().extracting(MemoryMatch::pullRequestNumber).isEqualTo(33);
    }

    @Test
    void should_return_nothing_when_the_repository_filter_matches_no_analysis() {
        index("Dancan254/epsilon", 44, "add metrics", "Adds Micrometer metrics.", "GET", "/metrics");

        var matches = analysisMemory.search("metrics", "Dancan254/nonexistent", 5);

        assertThat(matches).isEmpty();
    }

    private UUID index(String repository, int number, String title, String summary,
            String httpMethod, String path) {
        var analysisId = UUID.randomUUID();
        var snapshot = new PullRequestSnapshot(RepositoryCoordinates.parse(repository), number, title,
                summary, "base", "head", List.of(), 1);
        var facts = new StructuralFacts(
                List.of(new EndpointChange(EndpointChangeKind.ADDED, httpMethod, path, "DemoController", "handle()")),
                List.of(), List.of(), ComponentGraph.empty(), 1, 0);
        var report = new AnalysisReport(summary, RiskLevel.LOW, "No schema change.",
                List.of(), List.of(), List.of());
        analysisMemory.index(analysisId, snapshot, facts, report);
        return analysisId;
    }
}
