package com.alza36.shared.ai;

import org.springframework.ai.chat.prompt.ChatOptions;

/**
 * Settings of one LLM call. Each use (generation, verification, tutoring) reads its own settings from
 * application.yml; building ChatOptions stays in one place.
 *
 * <p>No temperature is sent: current Claude models reject non-default values (400).
 */
public record ModelSettings(String model, int maxTokens) {

    public ChatOptions toOptions() {
        return ChatOptions.builder()
                .model(model)
                .maxTokens(maxTokens)
                .build();
    }
}
