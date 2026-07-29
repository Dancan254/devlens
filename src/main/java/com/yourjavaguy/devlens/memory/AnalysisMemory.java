package com.yourjavaguy.devlens.memory;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EntityChange;
import com.yourjavaguy.devlens.inspect.StructuralFacts;
import com.yourjavaguy.devlens.report.AnalysisReport;

@Service
public class AnalysisMemory {

    static final String REPOSITORY = "repository";
    static final String ANALYSIS_ID = "analysisId";
    static final String PULL_REQUEST_NUMBER = "pullRequestNumber";
    static final String TITLE = "title";
    static final String BREAKING = "hasBreakingChanges";

    private static final int EXCERPT_LENGTH = 400;
    private static final int OVER_FETCH = 4;
    private static final int MAX_TOP_K = 100;

    private static final Logger log = LoggerFactory.getLogger(AnalysisMemory.class);

    private final VectorStore vectorStore;

    public AnalysisMemory(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void index(UUID analysisId, String repository, int pullRequestNumber, String title,
            StructuralFacts facts, AnalysisReport report) {
        var safeTitle = title == null ? "" : title;
        var document = new Document(
                analysisId.toString(),
                renderContent(repository, pullRequestNumber, safeTitle, facts, report),
                Map.of(
                        ANALYSIS_ID, analysisId.toString(),
                        REPOSITORY, repository,
                        PULL_REQUEST_NUMBER, pullRequestNumber,
                        TITLE, safeTitle,
                        BREAKING, !facts.breakingEndpointChanges().isEmpty()));
        vectorStore.delete(List.of(analysisId.toString()));
        vectorStore.add(List.of(document));
        log.info("Indexed analysis {} for {}#{}", analysisId, repository, pullRequestNumber);
    }

    public List<MemoryMatch> search(String query, String repository, int limit) {
        var wanted = limit < 1 ? 5 : limit;
        // A pull request analysed more than once has one document per analysis, so over-fetch and
        // collapse to the best-scoring analysis per pull request before applying the caller's limit.
        var request = SearchRequest.builder()
                .query(query)
                .topK(Math.min(wanted * OVER_FETCH, MAX_TOP_K));
        if (repository != null && !repository.isBlank()) {
            request.filterExpression("%s == '%s'".formatted(REPOSITORY, repository));
        }
        var results = vectorStore.similaritySearch(request.build());
        if (results == null) {
            return List.of();
        }
        return results.stream()
                .map(AnalysisMemory::toMatch)
                .collect(java.util.stream.Collectors.toMap(
                        match -> match.repository() + "#" + match.pullRequestNumber(),
                        match -> match,
                        (first, second) -> first.score() >= second.score() ? first : second,
                        java.util.LinkedHashMap::new))
                .values()
                .stream()
                .sorted(java.util.Comparator.comparingDouble(MemoryMatch::score).reversed())
                .limit(wanted)
                .toList();
    }

    private static MemoryMatch toMatch(Document document) {
        var metadata = document.getMetadata();
        return new MemoryMatch(
                UUID.fromString(String.valueOf(metadata.get(ANALYSIS_ID))),
                String.valueOf(metadata.getOrDefault(REPOSITORY, "")),
                Integer.parseInt(String.valueOf(metadata.getOrDefault(PULL_REQUEST_NUMBER, "0"))),
                String.valueOf(metadata.getOrDefault(TITLE, "")),
                excerpt(document.getText()),
                document.getScore() == null ? 0.0 : document.getScore());
    }

    private static String excerpt(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= EXCERPT_LENGTH ? text : text.substring(0, EXCERPT_LENGTH) + "…";
    }

    private static String renderContent(String repository, int pullRequestNumber, String title,
            StructuralFacts facts, AnalysisReport report) {
        var content = new StringBuilder();
        content.append(repository).append(" #").append(pullRequestNumber).append("\n");
        content.append(title).append("\n\n");
        content.append(report.summary()).append("\n\n");
        content.append("Deployment risk: ").append(report.deploymentRisk())
                .append(" — ").append(report.riskRationale()).append("\n");
        if (!facts.endpointChanges().isEmpty()) {
            content.append("Endpoint changes:\n");
            facts.endpointChanges().stream().map(EndpointChange::describe)
                    .forEach(change -> content.append("- ").append(change).append("\n"));
        }
        if (!facts.entityChanges().isEmpty()) {
            content.append("Entity changes:\n");
            facts.entityChanges().stream().map(EntityChange::describe)
                    .forEach(change -> content.append("- ").append(change).append("\n"));
        }
        if (!facts.addedMigrations().isEmpty()) {
            content.append("New migrations:\n");
            facts.addedMigrations().forEach(migration -> content.append("- ").append(migration).append("\n"));
        }
        if (!report.reviewHotspots().isEmpty()) {
            content.append("Review hotspots: ").append(String.join(", ", report.reviewHotspots())).append("\n");
        }
        return content.toString();
    }
}
