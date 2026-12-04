package com.alza36.service.credit.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(CreditProperties.class)
class CreditConfig {

    @Bean
    Pricing pricing(CreditProperties properties) {
        return new Pricing(properties);
    }
}
