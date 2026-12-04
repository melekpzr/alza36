package com.alza36.service.learning.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(DailySetProperties.class)
class LearningConfig {

    @Bean
    Sm2Scheduler sm2Scheduler() {
        return new Sm2Scheduler();
    }
}
