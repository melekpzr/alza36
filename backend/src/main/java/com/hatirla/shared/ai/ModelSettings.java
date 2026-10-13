package com.hatirla.shared.ai;

import org.springframework.ai.chat.prompt.ChatOptions;

/**
 * Bir LLM çağrısının ayarları. Her kullanım yeri (üretim, doğrulama, anlatım)
 * kendi ayarını application.yml'den alır; ChatOptions kurulumu tek yerde kalır.
 */
public record ModelSettings(String model, double temperature, int maxTokens) {

    public ChatOptions toOptions() {
        return ChatOptions.builder()
                .model(model)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .build();
    }
}
