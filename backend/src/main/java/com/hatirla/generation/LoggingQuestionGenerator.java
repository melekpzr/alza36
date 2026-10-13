package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog.TopicInfo;
import com.hatirla.catalog.QuestionDraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/** AI kapalıyken kullanılır: soru üretmez, sadece log yazar. */
class LoggingQuestionGenerator implements QuestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(LoggingQuestionGenerator.class);

    @Override
    public List<QuestionDraft> generate(TopicInfo topic, int count, List<String> avoidPrompts) {
        log.info("[AI kapalı] '{} / {}' için {} soru üretilecekti", topic.fieldName(), topic.topicName(), count);
        return List.of();
    }
}
