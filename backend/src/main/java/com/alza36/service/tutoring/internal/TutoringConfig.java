package com.alza36.service.tutoring.internal;

import com.alza36.shared.ai.ChatClients;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TutoringProperties.class)
class TutoringConfig {

    @Bean
    Tutor tutor(ChatClients ai, TutoringProperties properties) {
        return ai.client()
                .<Tutor>map(client -> new LlmTutor(client, properties.tutor()))
                .orElseGet(UnavailableTutor::new);
    }
}
