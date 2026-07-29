package com.yourjavaguy.devlens.github;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.yourjavaguy.devlens.common.GitHubApiException;

@Service
public class RepositoryArchiveReader {

    private static final Logger log = LoggerFactory.getLogger(RepositoryArchiveReader.class);

    private final RestClient gitHubRestClient;
    private final GitHubProperties properties;

    public RepositoryArchiveReader(RestClient gitHubRestClient, GitHubProperties properties) {
        this.gitHubRestClient = gitHubRestClient;
        this.properties = properties;
    }

    /**
     * One request for the whole repository rather than one per file — a per-file walk would exhaust
     * the rate limit on any repository worth drawing.
     */
    public Map<String, String> readProductionJavaSources(RepositoryCoordinates repository, String ref) {
        try {
            return gitHubRestClient.get()
                    .uri("/repos/{owner}/{repo}/zipball/{ref}", repository.owner(), repository.name(), ref)
                    .exchange((request, response) -> readArchive(response.getBody(), repository, ref));
        }
        catch (RestClientException exception) {
            throw new GitHubApiException(
                    "Failed to download %s at %s".formatted(repository.fullName(), ref), exception);
        }
    }

    private Map<String, String> readArchive(InputStream body, RepositoryCoordinates repository, String ref) {
        var sources = new LinkedHashMap<String, String>();
        var totalBytes = 0L;
        var entriesSeen = 0;
        try (var zip = new ZipInputStream(body, StandardCharsets.UTF_8)) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (++entriesSeen > properties.maxArchiveEntries()) {
                    log.warn("Stopped reading {} at {} after {} entries",
                            repository.fullName(), ref, entriesSeen);
                    break;
                }
                if (entry.isDirectory() || !isProductionJavaSource(entry.getName())) {
                    continue;
                }
                var content = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                totalBytes += content.length();
                if (totalBytes > properties.maxArchiveBytes()) {
                    log.warn("Stopped reading {} at {} after {} source bytes",
                            repository.fullName(), ref, totalBytes);
                    break;
                }
                sources.put(stripArchiveRoot(entry.getName()), content);
            }
        }
        catch (IOException exception) {
            throw new GitHubApiException(
                    "Failed to read the archive of %s at %s".formatted(repository.fullName(), ref), exception);
        }
        log.info("Read {} production Java sources from {} at {}", sources.size(), repository.fullName(), ref);
        return sources;
    }

    private static boolean isProductionJavaSource(String name) {
        return name.endsWith(".java")
                && !name.contains("/src/test/")
                && !name.contains("/target/")
                && !name.contains("/build/");
    }

    /** GitHub archives nest everything under a generated {@code owner-repo-sha/} directory. */
    private static String stripArchiveRoot(String name) {
        var slash = name.indexOf('/');
        return slash < 0 ? name : name.substring(slash + 1);
    }
}
