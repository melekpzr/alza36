package com.hatirla.generation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/** Yer tutucu: LLM bağlanana kadar sadece log yazar, soru üretmez. Gerçek üretici gelince silinecek. */
@Component
class LoggingQuestionGenerator implements QuestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(LoggingQuestionGenerator.class);

    @Override
    public List<GeneratedQuestion> generate(String topicName, int count) {
        log.info("[stub] '{}' konusu için {} soru üretilecekti (LLM henüz bağlı değil)", topicName, count);
        return List.of();
    }
}
