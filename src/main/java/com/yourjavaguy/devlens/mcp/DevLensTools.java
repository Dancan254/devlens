package com.yourjavaguy.devlens.mcp;

import java.util.List;
import java.util.UUID;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.analysis.AnalysisService;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;
import com.yourjavaguy.devlens.memory.AnalysisMemory;
import com.yourjavaguy.devlens.memory.MemoryMatch;

@Component
public class DevLensTools {

    private final AnalysisMemory analysisMemory;

    // Resolved on use, not on construction. Spring AI's tool-calling autoconfiguration pulls every
    // ToolCallbackProvider into the ChatClient's dependency graph, and AnalysisService needs that same
    // ChatClient to write reports — injecting it directly closes the cycle.
    private final ObjectProvider<AnalysisService> analysisServiceProvider;

    public DevLensTools(AnalysisMemory analysisMemory, ObjectProvider<AnalysisService> analysisServiceProvider) {
        this.analysisMemory = analysisMemory;
        this.analysisServiceProvider = analysisServiceProvider;
    }

    private AnalysisService analysisService() {
        return analysisServiceProvider.getObject();
    }

    @Tool(description = """
            Search previously analysed pull requests by concept rather than by keyword. Use this to
            answer questions like "which pull requests touched authentication" or "when did we change
            the caching strategy". Returns the matching pull requests with a short excerpt of each
            analysis.""")
    public List<MemoryMatch> searchChanges(
            @ToolParam(description = "What to look for, in plain language") String query,
            @ToolParam(required = false, description = "Restrict to one repository, as owner/name")
            String repository,
            @ToolParam(required = false, description = "How many results to return; defaults to 5")
            Integer limit) {
        return analysisMemory.search(query, repository, limit == null ? 5 : limit);
    }

    @Tool(description = """
            Explain one analysed pull request in full: summary, deployment risk, breaking changes,
            the endpoints and entity fields that changed, and which files were actually read.
            Takes the analysis id returned by searchChanges or analyzePullRequest.""")
    public AnalysisDetail explainPullRequest(
            @ToolParam(description = "The analysis id, a UUID") String analysisId) {
        var analysis = analysisService().findById(UUID.fromString(analysisId));
        return AnalysisDetail.from(analysis);
    }

    @Tool(description = """
            List the pull requests in a repository whose analysis found a breaking API change —
            an endpoint that was removed or whose handler signature changed. Additive changes are
            not breaking and are excluded.""")
    public List<AnalysisDetail> listBreakingChanges(
            @ToolParam(description = "The repository, as owner/name") String repository) {
        return analysisService().findByRepository(repository).stream()
                .filter(analysis -> analysis.endpointChanges().stream()
                        .anyMatch(change -> change.kind().isBreaking()))
                .map(AnalysisDetail::from)
                .toList();
    }

    @Tool(description = """
            Start a new analysis of a pull request that has not been analysed yet. Returns
            immediately with an analysis id; the analysis runs in the background and can take
            several minutes. Poll with explainPullRequest until its status is COMPLETED.""")
    public AnalysisDetail analyzePullRequest(
            @ToolParam(description = "The repository, as owner/name") String repository,
            @ToolParam(description = "The pull request number") int pullRequestNumber) {
        return AnalysisDetail.from(
                analysisService().start(new AnalyzePullRequestRequest(repository, pullRequestNumber)));
    }
}
