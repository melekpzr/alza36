package com.hatirla.generation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LLM yapılandırılmışsa (HATIRLA_CHAT_MODEL=anthropic ve ANTHROPIC_API_KEY) gerçek üretici ve
 * doğrulayıcı kurulur. Yapılandırılmamışsa uygulama yine açılır: üretim log'a yazar, doğrulama atlanır.
 *
 * <p>Kod yalnızca Spring AI'ın {@link ChatModel} soyutlamasına bağlı. Başka bir sağlayıcıya
 * geçmek için pom'daki starter'ı ve application.yml'deki ayarı değiştirmek yeterli.
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    QuestionGenerator questionGenerator(ObjectProvider<ChatModel> chatModel, AiProperties properties) {
        ChatModel model = chatModel.getIfAvailable();
        if (model == null) {
            log.warn("Chat modeli yapılandırılmamış; soru üretimi kapalı (HATIRLA_CHAT_MODEL=anthropic ile açılır)");
            return new LoggingQuestionGenerator();
        }
        return new LlmQuestionGenerator(ChatClient.create(model), properties);
    }

    @Bean
    QuestionVerifier questionVerifier(ObjectProvider<ChatModel> chatModel, AiProperties properties) {
        ChatModel model = chatModel.getIfAvailable();
        if (model == null) {
            return question -> Verdict.skipped("chat modeli yapılandırılmamış");
        }
        return new LlmQuestionVerifier(ChatClient.create(model), properties);
    }
}
