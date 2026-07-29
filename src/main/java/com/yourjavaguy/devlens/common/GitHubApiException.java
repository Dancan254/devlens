package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class GitHubApiException extends DevLensException {

    public GitHubApiException(String message) {
        super(HttpStatus.BAD_GATEWAY, "GitHub API Error", message);
    }

    public GitHubApiException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, "GitHub API Error", message, cause);
    }
}
