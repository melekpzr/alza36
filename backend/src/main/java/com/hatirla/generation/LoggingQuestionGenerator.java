package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog.TopicInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/** LLM yapılandırılmadığında (HATIRLA_CHAT_MODEL=none) kullanılır: sadece log yazar. */
class LoggingQuestionGenerator implements QuestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(LoggingQuestionGenerator.class);

    @Override
    public List<GeneratedQuestion> generate(TopicInfo topic, int count, List<String> avoidPrompts) {
        log.info("[AI kapalı] '{} / {}' için {} soru üretilecekti", topic.fieldName(), topic.topicName(), count);
        return List.of();
    }
}
