package com.hatirla.curation.internal;

import com.hatirla.shared.ai.ChatClients;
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
}
