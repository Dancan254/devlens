package com.yourjavaguy.devlens.github;

import java.net.URI;
import java.util.List;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange(accept = "application/vnd.github+json")
public interface GitHubClient {

    @GetExchange("/repos/{owner}/{repo}/pulls/{number}")
    PullRequestDetail getPullRequest(@PathVariable String owner,
            @PathVariable String repo,
            @PathVariable int number);

    @GetExchange("/repos/{owner}/{repo}/pulls/{number}/files")
    List<PullRequestFile> listPullRequestFiles(@PathVariable String owner,
            @PathVariable String repo,
            @PathVariable int number,
            @RequestParam("per_page") int perPage,
            @RequestParam int page);

    @GetExchange(accept = "application/vnd.github.raw")
    String getRawFile(URI uri);
}
