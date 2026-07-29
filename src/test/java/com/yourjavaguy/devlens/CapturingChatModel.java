package com.yourjavaguy.devlens;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

public class CapturingChatModel implements ChatModel {

    private final String cannedResponse;
    private final AtomicReference<Prompt> lastPrompt = new AtomicReference<>();

    public CapturingChatModel(String cannedResponse) {
        this.cannedResponse = cannedResponse;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        lastPrompt.set(prompt);
        return new ChatResponse(List.of(new Generation(new AssistantMessage(cannedResponse))));
    }

    public Prompt lastPrompt() {
        return lastPrompt.get();
    }

    public void reset() {
        lastPrompt.set(null);
    }
}
