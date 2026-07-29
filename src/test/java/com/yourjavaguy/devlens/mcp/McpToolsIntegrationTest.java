package com.yourjavaguy.devlens.mcp;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.yourjavaguy.devlens.BaseIntegrationTest;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolsIntegrationTest extends BaseIntegrationTest {

    @Autowired
    @Qualifier("devLensToolCallbackProvider")
    private ToolCallbackProvider toolCallbackProvider;

    @Test
    void should_expose_every_devlens_tool_over_mcp() {
        var toolNames = java.util.Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .map(callback -> callback.getToolDefinition().name())
                .toList();

        assertThat(toolNames).containsExactlyInAnyOrder(
                "searchChanges", "explainPullRequest", "listBreakingChanges", "analyzePullRequest",
                "describeArchitecture", "buildArchitecture");
    }

    @Test
    void should_describe_every_tool_so_a_client_knows_when_to_call_it() {
        var callbacks = toolCallbackProvider.getToolCallbacks();

        assertThat(callbacks)
                .allSatisfy(callback -> assertThat(callback.getToolDefinition().description()).isNotBlank());
    }

    @Test
    void should_publish_an_input_schema_for_every_tool() {
        var callbacks = toolCallbackProvider.getToolCallbacks();

        assertThat(callbacks)
                .allSatisfy(callback -> assertThat(callback.getToolDefinition().inputSchema()).contains("properties"));
    }
}
