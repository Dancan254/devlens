package com.yourjavaguy.devlens.github;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PullRequestDetail(
        int number,
        String title,
        String body,
        String state,
        CommitReference base,
        CommitReference head,
        @JsonProperty("changed_files") int changedFiles,
        int additions,
        int deletions,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("merged_at") Instant mergedAt) {

    public record CommitReference(String sha, String ref) {
    }
}
