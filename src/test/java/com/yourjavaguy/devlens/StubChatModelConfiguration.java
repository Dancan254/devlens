package com.yourjavaguy.devlens;

import java.util.List;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
public class StubChatModelConfiguration {

    private static final String CANNED_REPORT = """
            {
              "summary": "Adds a chat endpoint and widens the job listing schema.",
              "deploymentRisk": "MEDIUM",
              "riskRationale": "Entity fields changed without a migration in this pull request.",
              "breakingChanges": [
                {"change": "GET /api/jobs signature changed", "impact": "Callers passing positional arguments break."}
              ],
              "reviewHotspots": ["JobController", "JobListing"],
              "affectedModules": ["api", "domain"]
            }
            """;

    @Bean
    ChatModel stubChatModel() {
        return prompt -> new ChatResponse(List.of(new Generation(new AssistantMessage(CANNED_REPORT))));
    }

    @Bean
    org.springframework.ai.embedding.EmbeddingModel stubEmbeddingModel() {
        return new StubEmbeddingModel();
    }
}
