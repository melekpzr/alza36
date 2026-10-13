package com.hatirla.generation;

import com.hatirla.shared.ai.ChatClients;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI yapılandırılmışsa gerçek üretici ve doğrulayıcı kurulur. Değilse uygulama yine açılır:
 * üretim log'a yazar, doğrulama atlanır.
 */
@Configuration
@EnableConfigurationProperties(GenerationProperties.class)
class GenerationConfig {

    private static final Logger log = LoggerFactory.getLogger(GenerationConfig.class);

    @Bean
    QuestionGenerator questionGenerator(ChatClients ai, GenerationProperties properties) {
        return ai.client()
                .<QuestionGenerator>map(client -> new LlmQuestionGenerator(client, properties.writer()))
                .orElseGet(() -> {
                    log.warn("AI yapılandırılmamış; soru üretimi kapalı (HATIRLA_CHAT_MODEL=anthropic ile açılır)");
                    return new LoggingQuestionGenerator();
                });
    }

    @Bean
    QuestionVerifier questionVerifier(ChatClients ai, GenerationProperties properties) {
        return ai.client()
                .<QuestionVerifier>map(client -> new LlmQuestionVerifier(client, properties.verifier()))
                .orElseGet(() -> question -> Verdict.skipped("AI yapılandırılmamış"));
    }
}
