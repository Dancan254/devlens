package com.yourjavaguy.devlens.github;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "GITHUB_TOKEN", matches = ".+")
class PullRequestReaderContractTest {

    private static final RepositoryCoordinates JOBCRAWLER = new RepositoryCoordinates("Dancan254", "jobcrawler");

    private PullRequestReader reader;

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
    }

    @Test
    void should_return_base_and_head_commits_when_reading_a_real_pull_request() {
        var snapshot = reader.read(JOBCRAWLER, 2);

        assertThat(snapshot.number()).isEqualTo(2);
        assertThat(snapshot.baseSha()).isNotBlank();
        assertThat(snapshot.headSha()).isNotBlank();
    }

    @Test
    void should_return_changed_files_carrying_patches_when_reading_a_real_pull_request() {
        var snapshot = reader.read(JOBCRAWLER, 2);

        assertThat(snapshot.changedFiles()).isNotEmpty();
        assertThat(snapshot.changedFiles()).anyMatch(file -> !file.patch().isBlank());
    }

    @Test
    void should_return_full_compilation_unit_when_reading_a_java_source_at_head() {
        var snapshot = reader.read(JOBCRAWLER, 2);
        var javaSource = snapshot.javaSources().stream()
                .filter(file -> file.status().existsAtHead())
                .findFirst()
                .orElseThrow();

        var source = reader.readSource(JOBCRAWLER, javaSource.path(), snapshot.headSha());

        assertThat(source).isPresent();
        assertThat(source.get()).contains("package ");
    }

    @Test
    void should_return_empty_when_the_path_does_not_exist_at_that_ref() {
        var source = reader.readSource(JOBCRAWLER, "src/main/java/does/not/Exist.java", "main");

        assertThat(source).isEmpty();
    }
}
