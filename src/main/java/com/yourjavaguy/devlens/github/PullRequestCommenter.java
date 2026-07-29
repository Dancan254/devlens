package com.yourjavaguy.devlens.github;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import com.yourjavaguy.devlens.common.GitHubApiException;

@Service
public class PullRequestCommenter {

    public static final String MARKER = "<!-- devlens:analysis -->";

    private static final Logger log = LoggerFactory.getLogger(PullRequestCommenter.class);
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 5;

    private final GitHubClient gitHubClient;

    public PullRequestCommenter(GitHubClient gitHubClient) {
        this.gitHubClient = gitHubClient;
    }

    public String publish(RepositoryCoordinates repository, int pullRequestNumber, String markdown) {
        var body = new CommentBody(markdown);
        try {
            var existing = findExistingComment(repository, pullRequestNumber);
            var comment = existing
                    .map(previous -> gitHubClient.updateIssueComment(
                            repository.owner(), repository.name(), previous.id(), body))
                    .orElseGet(() -> gitHubClient.createIssueComment(
                            repository.owner(), repository.name(), pullRequestNumber, body));
            log.info("{} DevLens comment on {}#{}", existing.isPresent() ? "Updated" : "Created",
                    repository.fullName(), pullRequestNumber);
            return comment.htmlUrl();
        }
        catch (RestClientException exception) {
            throw new GitHubApiException(
                    "Failed to publish the analysis comment on %s#%d"
                            .formatted(repository.fullName(), pullRequestNumber),
                    exception);
        }
    }

    private java.util.Optional<IssueComment> findExistingComment(RepositoryCoordinates repository, int number) {
        for (var page = 1; page <= MAX_PAGES; page++) {
            List<IssueComment> comments = gitHubClient.listIssueComments(
                    repository.owner(), repository.name(), number, PAGE_SIZE, page);
            if (comments == null || comments.isEmpty()) {
                return java.util.Optional.empty();
            }
            var found = comments.stream()
                    .filter(comment -> comment.body() != null && comment.body().contains(MARKER))
                    .findFirst();
            if (found.isPresent()) {
                return found;
            }
            if (comments.size() < PAGE_SIZE) {
                return java.util.Optional.empty();
            }
        }
        return java.util.Optional.empty();
    }
}
