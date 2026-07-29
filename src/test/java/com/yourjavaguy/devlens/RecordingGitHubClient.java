package com.yourjavaguy.devlens;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.yourjavaguy.devlens.github.CommentBody;
import com.yourjavaguy.devlens.github.GitHubClient;
import com.yourjavaguy.devlens.github.IssueComment;
import com.yourjavaguy.devlens.github.PullRequestDetail;
import com.yourjavaguy.devlens.github.PullRequestFile;

public class RecordingGitHubClient implements GitHubClient {

    public static final String BASE_SHA = "1111111111111111111111111111111111111111";
    public static final String HEAD_SHA = "2222222222222222222222222222222222222222";
    public static final String CONTROLLER_PATH = "src/main/java/demo/JobController.java";

    private static final String CONTROLLER_AT_BASE = """
            package demo;

            @RestController
            @RequestMapping("/api/v1/jobs")
            class JobController {

                @GetMapping("/{id}")
                JobResponse findById(UUID id) { return null; }
            }
            """;

    private static final String CONTROLLER_AT_HEAD = """
            package demo;

            @RestController
            @RequestMapping("/api/v1/jobs")
            class JobController {

                @GetMapping("/{id}")
                JobResponse findById(UUID id) { return null; }

                @PostMapping
                JobResponse create(JobRequest request) { return null; }
            }
            """;

    private final List<IssueComment> existingComments = new ArrayList<>();
    private final List<String> createdBodies = new ArrayList<>();
    private final List<String> updatedBodies = new ArrayList<>();

    public List<String> createdBodies() {
        return List.copyOf(createdBodies);
    }

    public List<String> updatedBodies() {
        return List.copyOf(updatedBodies);
    }

    public void seedExistingComment(long id, String body) {
        existingComments.add(new IssueComment(id, body, "https://github.test/comment/" + id));
    }

    public void reset() {
        existingComments.clear();
        createdBodies.clear();
        updatedBodies.clear();
    }

    @Override
    public PullRequestDetail getPullRequest(String owner, String repo, int number) {
        return new PullRequestDetail(number, "add a job creation endpoint", "Adds POST /api/v1/jobs.",
                "open",
                new PullRequestDetail.CommitReference(BASE_SHA, "main"),
                new PullRequestDetail.CommitReference(HEAD_SHA, "feat/create-job"),
                1, 4, 0, Instant.parse("2026-07-01T10:00:00Z"), null);
    }

    @Override
    public List<PullRequestFile> listPullRequestFiles(String owner, String repo, int number,
            int perPage, int page) {
        if (page > 1) {
            return List.of();
        }
        return List.of(new PullRequestFile(CONTROLLER_PATH, "modified", 4, 0, 4,
                "@@ -7,4 +7,8 @@\n+    @PostMapping\n+    JobResponse create(JobRequest request) { return null; }", null));
    }

    @Override
    public String getRawFile(URI uri) {
        return uri.toString().contains(BASE_SHA) ? CONTROLLER_AT_BASE : CONTROLLER_AT_HEAD;
    }

    @Override
    public List<IssueComment> listIssueComments(String owner, String repo, int number, int perPage, int page) {
        return page > 1 ? List.of() : List.copyOf(existingComments);
    }

    @Override
    public IssueComment createIssueComment(String owner, String repo, int number, CommentBody body) {
        createdBodies.add(body.body());
        return new IssueComment(1L, body.body(), "https://github.test/created");
    }

    @Override
    public IssueComment updateIssueComment(String owner, String repo, long commentId, CommentBody body) {
        updatedBodies.add(body.body());
        return new IssueComment(commentId, body.body(), "https://github.test/updated/" + commentId);
    }
}
