package com.yourjavaguy.devlens.report;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.prompt.DefaultChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import com.yourjavaguy.devlens.BaseIntegrationTest;
import com.yourjavaguy.devlens.CapturingChatModel;
import com.yourjavaguy.devlens.StubGitHubClientConfiguration;
import com.yourjavaguy.devlens.analysis.AnalysisService;
import com.yourjavaguy.devlens.analysis.dto.AnalyzePullRequestRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * The MCP tools must never reach the model that writes reports. Spring AI's tool-calling
 * autoconfiguration collects every ToolCallbackProvider in the context, so the tools are resolvable
 * by name — and nothing but this test stops someone attaching them to the report ChatClient, where
 * a report could then call analyzePullRequest and trigger analyses recursively.
 */
@Import(StubGitHubClientConfiguration.class)
class ReportToolIsolationIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AnalysisService analysisService;

    @Autowired
    private CapturingChatModel chatModel;

    @Test
    void should_send_options_that_cannot_carry_tools_at_all() {
        var prompt = capturePrompt();

        assertThat(prompt.getOptions())
                .as("the report prompt should not use tool-calling options; if this changes, "
                        + "check that no MCP tool has been attached to the report ChatClient")
                .isInstanceOf(DefaultChatOptions.class);
    }

    @Test
    void should_offer_no_tool_to_the_model_that_writes_the_report() {
        var prompt = capturePrompt();

        assertThat(toolCallbackNames(prompt)).isEmpty();
    }

    @Test
    void should_never_expose_the_analysis_trigger_to_the_report_model() {
        var prompt = capturePrompt();

        assertThat(toolCallbackNames(prompt)).doesNotContain("analyzePullRequest");
    }

    private Prompt capturePrompt() {
        chatModel.reset();
        var id = analysisService.start(new AnalyzePullRequestRequest("Dancan254/jobcrawler", 2)).id();
        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> analysisService.findById(id).status().isTerminal());
        return chatModel.lastPrompt();
    }

    private static List<String> toolCallbackNames(Prompt prompt) {
        if (prompt == null || !(prompt.getOptions() instanceof ToolCallingChatOptions options)) {
            return List.of();
        }
        return options.getToolCallbacks().stream()
                .map(callback -> callback.getToolDefinition().name())
                .toList();
    }
}
