package com.yourjavaguy.devlens.analysis.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AnalyzePullRequestRequest(
        @NotBlank
        @Pattern(regexp = "[^/\\s]+/[^/\\s]+", message = "must be in owner/name form")
        String repository,

        @Min(value = 1, message = "must be a positive pull request number")
        int pullRequestNumber,

        Boolean publishComment,

        String headSha) {

    public AnalyzePullRequestRequest {
        publishComment = publishComment != null && publishComment;
    }

    public AnalyzePullRequestRequest(String repository, int pullRequestNumber) {
        this(repository, pullRequestNumber, false, null);
    }

    public AnalyzePullRequestRequest(String repository, int pullRequestNumber, boolean publishComment) {
        this(repository, pullRequestNumber, publishComment, null);
    }
}
