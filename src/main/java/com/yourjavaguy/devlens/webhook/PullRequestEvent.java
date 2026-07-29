package com.yourjavaguy.devlens.webhook;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PullRequestEvent(
        String action,
        @JsonProperty("pull_request") PullRequestPayload pullRequest,
        RepositoryPayload repository) {

    public record PullRequestPayload(int number, String state, boolean draft, HeadPayload head) {

        public String headSha() {
            return head == null ? null : head.sha();
        }
    }

    public record HeadPayload(String sha) {
    }

    public record RepositoryPayload(@JsonProperty("full_name") String fullName) {
    }

    public boolean isAnalysable() {
        return pullRequest != null
                && pullRequest.number() > 0
                && !pullRequest.draft()
                && repository != null
                && repository.fullName() != null
                && !repository.fullName().isBlank();
    }
}
