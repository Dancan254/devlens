package com.yourjavaguy.devlens.narration;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import com.yourjavaguy.devlens.inspect.EndpointChange;
import com.yourjavaguy.devlens.inspect.EntityChange;
import com.yourjavaguy.devlens.inspect.StructuralFacts;
import com.yourjavaguy.devlens.report.AnalysisReport;

@Component
public class NarrationScriptWriter {

    private static final String SYSTEM_PROMPT = """
            You write short voiceover scripts that will be read aloud by a speech synthesiser.

            Write plain spoken prose. No markdown, no bullet characters, no headings, no emoji, and
            no stage directions. Never write symbols that sound wrong when read: say "slash api slash
            chat" rather than "/api/chat", and "the JobListing entity" rather than "`JobListing`".

            Say what changed and why it matters, in the order a reviewer would want it. Open with the
            single most important thing rather than a preamble — never begin with "in this video" or
            "today we are looking at".

            The structural facts you are given were extracted by parsing the source and are reliable.
            The assessment was written by a model and may be wrong, so soften it: "this looks like",
            "the risk here is". Never state a model opinion as though it were parsed fact.
            """;

    private final ChatClient chatClient;
    private final NarrationProperties properties;

    public NarrationScriptWriter(ChatClient.Builder chatClientBuilder, NarrationProperties properties) {
        this.chatClient = chatClientBuilder.defaultSystem(SYSTEM_PROMPT).build();
        this.properties = properties;
    }

    public String write(String repository, int pullRequestNumber, String title,
            StructuralFacts facts, AnalysisReport report) {
        var prompt = """
                Write a voiceover of at most %d words about this pull request.

                Repository: %s
                Pull request: %d
                Title: %s

                Parsed facts, reliable:
                %s

                Model assessment, may be wrong:
                Deployment risk %s. %s
                %s
                """.formatted(
                properties.maxWords(),
                repository,
                pullRequestNumber,
                title == null ? "(untitled)" : title,
                renderFacts(facts),
                report.deploymentRisk(),
                report.riskRationale(),
                report.summary());
        return chatClient.prompt().user(prompt).call().content();
    }

    private String renderFacts(StructuralFacts facts) {
        if (facts.isEmpty()) {
            return "No endpoints, entity fields or migrations changed.";
        }
        var rendered = new StringBuilder();
        facts.endpointChanges().stream().map(EndpointChange::describe)
                .forEach(change -> rendered.append("- ").append(change).append("\n"));
        facts.entityChanges().stream().map(EntityChange::describe)
                .forEach(change -> rendered.append("- ").append(change).append("\n"));
        facts.addedMigrations()
                .forEach(migration -> rendered.append("- new migration ").append(migration).append("\n"));
        if (facts.hasEntityChangeWithoutMigration()) {
            rendered.append("- entity fields changed with no migration in this pull request\n");
        }
        return rendered.toString();
    }
}
