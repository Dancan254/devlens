package com.yourjavaguy.devlens.github;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PullRequestFile(
        String filename,
        String status,
        int additions,
        int deletions,
        int changes,
        String patch,
        @JsonProperty("previous_filename") String previousFilename) {
}
