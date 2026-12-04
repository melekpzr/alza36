package com.alza36.shared.ai;

import org.springframework.ai.model.anthropic.autoconfigure.AnthropicChatProperties;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI adds a default temperature (0.8) to every request, and current Claude models reject any non-default
 * value with a 400. The default is cleared before the model is built, so no temperature is sent at all.
 * (An empty value in application.yml does not override the default.)
 */
@Configuration(proxyBeanMethods = false)
class AnthropicDefaults {

    @Bean
    static BeanPostProcessor dropDefaultTemperature() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof AnthropicChatProperties properties) {
                    properties.getOptions().setTemperature(null);
                }
                return bean;
            }
        };
    }
}
