package com.alza36.service.generation;

import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.TopicInfo;
import com.alza36.shared.message.LogMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/** Used while AI is off: generates nothing, only logs. */
class LoggingQuestionGenerator implements QuestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(LoggingQuestionGenerator.class);

    @Override
    public List<QuestionDraft> generate(TopicInfo topic, int count, List<String> avoidPrompts) {
        log.info(LogMessage.GENERATION_SKIPPED_AI_OFF.pattern(), count, topic.fieldName(), topic.topicName());
        return List.of();
    }
}
