package com.yourjavaguy.devlens.github;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import com.yourjavaguy.devlens.common.GitHubApiException;
import com.yourjavaguy.devlens.common.PullRequestNotFoundException;

@Service
public class PullRequestReader {

    private static final Logger log = LoggerFactory.getLogger(PullRequestReader.class);
    private static final int PAGE_SIZE = 100;

    private final GitHubClient gitHubClient;
    private final GitHubProperties properties;

    public PullRequestReader(GitHubClient gitHubClient, GitHubProperties properties) {
        this.gitHubClient = gitHubClient;
        this.properties = properties;
    }

    public PullRequestSnapshot read(RepositoryCoordinates repository, int number) {
        var detail = fetchDetail(repository, number);
        var files = fetchFiles(repository, number, detail.changedFiles());
        return new PullRequestSnapshot(
                repository,
                detail.number(),
                detail.title(),
                detail.body() == null ? "" : detail.body(),
                detail.base().sha(),
                detail.head().sha(),
                files,
                detail.changedFiles());
    }

    public Optional<String> readSource(RepositoryCoordinates repository, String path, String ref) {
        var uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
                .pathSegment("repos", repository.owner(), repository.name(), "contents")
                .path("/" + path)
                .queryParam("ref", ref)
                .build()
                .toUri();
        try {
            return Optional.ofNullable(gitHubClient.getRawFile(uri));
        }
        catch (HttpClientErrorException.NotFound ignored) {
            return Optional.empty();
        }
        catch (RestClientException exception) {
            throw new GitHubApiException("Failed to read %s at %s".formatted(path, ref), exception);
        }
    }

    private PullRequestDetail fetchDetail(RepositoryCoordinates repository, int number) {
        try {
            return gitHubClient.getPullRequest(repository.owner(), repository.name(), number);
        }
        catch (HttpClientErrorException.NotFound exception) {
            throw new PullRequestNotFoundException(repository.fullName(), number);
        }
        catch (RestClientException exception) {
            throw new GitHubApiException(
                    "Failed to fetch %s#%d".formatted(repository.fullName(), number), exception);
        }
    }

    private List<ChangedFile> fetchFiles(RepositoryCoordinates repository, int number, int totalChangedFiles) {
        var collected = new ArrayList<ChangedFile>();
        var pages = Math.min(pageCount(totalChangedFiles), pageCount(properties.maxChangedFiles()));
        try {
            for (var page = 1; page <= pages; page++) {
                var batch = gitHubClient.listPullRequestFiles(
                        repository.owner(), repository.name(), number, PAGE_SIZE, page);
                if (batch == null || batch.isEmpty()) {
                    break;
                }
                batch.stream().map(ChangedFile::from).forEach(collected::add);
                if (collected.size() >= properties.maxChangedFiles()) {
                    break;
                }
            }
        }
        catch (RestClientException exception) {
            throw new GitHubApiException(
                    "Failed to list files for %s#%d".formatted(repository.fullName(), number), exception);
        }
        if (collected.size() > properties.maxChangedFiles()) {
            collected.subList(properties.maxChangedFiles(), collected.size()).clear();
        }
        if (collected.size() < totalChangedFiles) {
            log.info("Pull request {}#{} changes {} files; reading the first {}",
                    repository.fullName(), number, totalChangedFiles, collected.size());
        }
        return List.copyOf(collected);
    }

    private static int pageCount(int items) {
        return Math.max(1, (items + PAGE_SIZE - 1) / PAGE_SIZE);
    }
}
