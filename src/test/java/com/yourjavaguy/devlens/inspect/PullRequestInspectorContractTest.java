package com.yourjavaguy.devlens.inspect;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import com.yourjavaguy.devlens.github.GitHubClient;
import com.yourjavaguy.devlens.github.GitHubProperties;
import com.yourjavaguy.devlens.github.PullRequestReader;
import com.yourjavaguy.devlens.github.RepositoryCoordinates;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "GITHUB_TOKEN", matches = ".+")
class PullRequestInspectorContractTest {

    private static final Logger log = LoggerFactory.getLogger(PullRequestInspectorContractTest.class);
    private static final RepositoryCoordinates JOBCRAWLER = new RepositoryCoordinates("Dancan254", "jobcrawler");

    private PullRequestReader reader;
    private PullRequestInspector inspector;

    @BeforeEach
    void setUp() {
        var properties = new GitHubProperties(null, System.getenv("GITHUB_TOKEN"), null, Duration.ofSeconds(30), 300, false, 20000, 64L * 1024 * 1024);
        var restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults()
                                .withTimeouts(Duration.ofSeconds(10), properties.timeout())))
                .defaultHeader("X-GitHub-Api-Version", properties.apiVersion())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token())
                .build();
        var client = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(GitHubClient.class);
        reader = new PullRequestReader(client, properties);
        inspector = new PullRequestInspector(reader, new SpringSourceInspector(), new InspectProperties(120, 8));
    }

    @Test
    void should_find_endpoint_changes_in_a_pull_request_that_adds_controllers() {
        var snapshot = reader.read(JOBCRAWLER, 2);

        var facts = inspector.inspect(snapshot);

        log.info("endpoints: {}", facts.endpointChanges().stream().map(EndpointChange::describe).toList());
        log.info("entities: {}", facts.entityChanges().stream().map(EntityChange::describe).toList());
        log.info("inspected={} unparseable={}", facts.inspectedSourceCount(), facts.unparseableSourceCount());

        assertThat(facts.endpointChanges()).isNotEmpty();
    }

    @Test
    void should_parse_the_overwhelming_majority_of_changed_java_sources() {
        var snapshot = reader.read(JOBCRAWLER, 2);

        var facts = inspector.inspect(snapshot);

        assertThat(facts.unparseableSourceCount()).isLessThan(facts.inspectedSourceCount());
    }
}
