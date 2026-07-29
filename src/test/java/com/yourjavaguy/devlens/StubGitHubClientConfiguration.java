package com.yourjavaguy.devlens;

import java.net.URI;
import java.time.Instant;
import java.util.List;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.yourjavaguy.devlens.github.GitHubClient;
import com.yourjavaguy.devlens.github.PullRequestDetail;
import com.yourjavaguy.devlens.github.PullRequestFile;

@TestConfiguration(proxyBeanMethods = false)
public class StubGitHubClientConfiguration {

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

    @Bean
    @Primary
    GitHubClient stubGitHubClient() {
        return new GitHubClient() {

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
        };
    }
}
