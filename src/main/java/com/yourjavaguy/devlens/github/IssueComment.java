package com.yourjavaguy.devlens.github;

import com.fasterxml.jackson.annotation.JsonProperty;

public record IssueComment(long id, String body, @JsonProperty("html_url") String htmlUrl) {
}
