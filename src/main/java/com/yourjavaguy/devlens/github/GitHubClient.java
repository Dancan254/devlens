package com.yourjavaguy.devlens.github;

import java.net.URI;
import java.util.List;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PatchExchange;
import org.springframework.web.service.annotation.PostExchange;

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

    @GetExchange("/repos/{owner}/{repo}/issues/{number}/comments")
    List<IssueComment> listIssueComments(@PathVariable String owner,
            @PathVariable String repo,
            @PathVariable int number,
            @RequestParam("per_page") int perPage,
            @RequestParam int page);

    @PostExchange("/repos/{owner}/{repo}/issues/{number}/comments")
    IssueComment createIssueComment(@PathVariable String owner,
            @PathVariable String repo,
            @PathVariable int number,
            @RequestBody CommentBody body);

    @PatchExchange("/repos/{owner}/{repo}/issues/comments/{commentId}")
    IssueComment updateIssueComment(@PathVariable String owner,
            @PathVariable String repo,
            @PathVariable long commentId,
            @RequestBody CommentBody body);
}
