package com.yourjavaguy.devlens.common;

import org.springframework.http.HttpStatus;

public class PullRequestNotFoundException extends DevLensException {

    public PullRequestNotFoundException(String repository, int pullRequestNumber) {
        super(HttpStatus.NOT_FOUND, "Pull Request Not Found",
                "No pull request %d in %s, or the repository is not visible to this token"
                        .formatted(pullRequestNumber, repository));
    }
}
