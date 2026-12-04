package com.alza36.service.notification;

import com.alza36.shared.message.LogMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(PushProperties.class)
class PushConfig {

    private static final Logger log = LoggerFactory.getLogger(PushConfig.class);
    /** Push services require a contact: an e-mail or a web address. */
    private static final String SUBJECT_FORMAT = "^(mailto:|https://).+";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    PushSender pushSender(PushProperties properties, ObjectMapper json, Clock clock) {
        if (!properties.configured()) {
            VapidKeys suggestion = VapidKeys.generate();
            log.warn(LogMessage.PUSH_KEYS_MISSING.pattern(), suggestion.publicKeyBase64(), suggestion.privateKeyBase64());
            return new LoggingPushSender();
        }
        if (properties.subject() == null || !properties.subject().matches(SUBJECT_FORMAT)) {
            throw new IllegalStateException(LogMessage.PUSH_SUBJECT_INVALID.format());
        }
        VapidKeys keys = VapidKeys.parse(properties.vapidPublicKey(), properties.vapidPrivateKey());
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new WebPushSender(keys, properties.subject(), http, json, clock);
    }
}
