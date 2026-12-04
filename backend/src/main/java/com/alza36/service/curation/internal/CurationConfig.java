package com.alza36.service.curation.internal;

import com.alza36.shared.ai.ChatClients;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CurationProperties.class)
class CurationConfig {

    @Bean
    FieldDesigner fieldDesigner(ChatClients ai, CurationProperties properties) {
        return ai.client()
                .<FieldDesigner>map(client -> new LlmFieldDesigner(client, properties.designer()))
                .orElseGet(UnavailableFieldDesigner::new);
    }

    /** Uses the designer's model: the same kind of editorial judgement. */
    @Bean
    TopicChecker topicChecker(ChatClients ai, CurationProperties properties) {
        return ai.client()
                .<TopicChecker>map(client -> new LlmTopicChecker(client, properties.designer()))
                .orElseGet(UnavailableTopicChecker::new);
    }
}
