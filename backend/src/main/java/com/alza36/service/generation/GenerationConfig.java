package com.alza36.service.generation;

import com.alza36.model.generation.Verdict;
import com.alza36.shared.ai.ChatClients;
import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * With AI configured, the real generator and verifier are created. Otherwise the application still starts:
 * generation only logs and verification is skipped.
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
                    log.warn(LogMessage.AI_NOT_CONFIGURED.pattern());
                    return new LoggingQuestionGenerator();
                });
    }

    @Bean
    QuestionVerifier questionVerifier(ChatClients ai, GenerationProperties properties) {
        return ai.client()
                .<QuestionVerifier>map(client -> new LlmQuestionVerifier(client, properties.verifier()))
                .orElseGet(() -> question -> Verdict.skipped(LogMessage.REVIEW_SKIPPED_AI_OFF.format()));
    }
}
