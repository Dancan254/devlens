package com.yourjavaguy.devlens.report;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;

import com.yourjavaguy.devlens.common.ReportGenerationException;
import com.yourjavaguy.devlens.github.PullRequestSnapshot;
import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EntityChange;
import com.yourjavaguy.devlens.inspect.StructuralFacts;

@Service
public class ReportGenerator {

    private static final Logger log = LoggerFactory.getLogger(ReportGenerator.class);

    private static final String SYSTEM_PROMPT = """
            You are a staff engineer reviewing a pull request in a Java/Spring codebase.

            You are given two kinds of input:

            1. STRUCTURAL FACTS — extracted by parsing the Java source at both the base and head
               commits. These are verified. Never contradict them, never invent endpoints or entity
               fields that are not listed, and never claim an endpoint changed if the facts do not
               say so. If the facts list no endpoint changes, the pull request changed no endpoints.

            2. PATCHES — the raw diff, possibly incomplete. The coverage note tells you what was
               omitted. Never describe a file you were not shown.

            Write for a reviewer who knows Java but has not read this pull request. Explain what
            changed and why it matters. Be specific and concrete: name types, endpoints and fields.
            Do not pad, do not restate the diff line by line, and do not speculate about intent the
            change does not support.

            Deployment risk means operational risk of merging: schema changes without migrations,
            removed or altered endpoints, changed configuration, new external dependencies.
            """;

    private final ChatClient chatClient;

    public ReportGenerator(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
    }

    @Retryable(includes = ReportGenerationException.class, maxRetries = 2, delay = 1000)
    public GeneratedReport generate(PullRequestSnapshot snapshot, StructuralFacts facts, RankedPatches patches) {
        var userPrompt = buildUserPrompt(snapshot, facts, patches);
        log.info("Requesting report for {}#{} with an estimated {} prompt tokens",
                snapshot.repository().fullName(), snapshot.number(), patches.coverage().estimatedTokens());
        try {
            var report = chatClient.prompt().user(userPrompt).call().entity(AnalysisReport.class);
            if (report == null || report.summary() == null || report.summary().isBlank()) {
                throw new ReportGenerationException("Model returned a report with no summary", null);
            }
            return new GeneratedReport(report, patches.coverage());
        }
        catch (ReportGenerationException exception) {
            throw exception;
        }
        catch (RuntimeException exception) {
            throw new ReportGenerationException(
                    "Model did not return a usable report for %s#%d"
                            .formatted(snapshot.repository().fullName(), snapshot.number()),
                    exception);
        }
    }

    private String buildUserPrompt(PullRequestSnapshot snapshot, StructuralFacts facts, RankedPatches patches) {
        return """
                # Pull request
                Repository: %s
                Number: %d
                Title: %s

                Description:
                %s

                # Structural facts (verified by static analysis)
                %s

                # Coverage
                %s

                # Patches
                %s
                """.formatted(
                snapshot.repository().fullName(),
                snapshot.number(),
                snapshot.title(),
                snapshot.body().isBlank() ? "(none)" : snapshot.body(),
                renderFacts(facts),
                patches.coverage().describe(),
                patches.renderedPatches());
    }

    private String renderFacts(StructuralFacts facts) {
        if (facts.isEmpty()) {
            return "No endpoint changes, no entity changes and no new migrations were detected.";
        }
        var rendered = new StringBuilder();
        rendered.append(renderSection("Endpoint changes",
                facts.endpointChanges().stream().map(EndpointChange::describe).toList()));
        rendered.append(renderSection("Entity changes",
                facts.entityChanges().stream().map(EntityChange::describe).toList()));
        rendered.append(renderSection("New migrations", facts.addedMigrations()));
        if (facts.hasEntityChangeWithoutMigration()) {
            rendered.append("- WARNING: entity fields changed but this pull request adds no Flyway migration.\n");
        }
        return rendered.toString();
    }

    private String renderSection(String title, List<String> items) {
        if (items.isEmpty()) {
            return "%s: none%n".formatted(title);
        }
        var rendered = new StringBuilder(title).append(":\n");
        items.forEach(item -> rendered.append("- ").append(item).append("\n"));
        return rendered.toString();
    }
}
