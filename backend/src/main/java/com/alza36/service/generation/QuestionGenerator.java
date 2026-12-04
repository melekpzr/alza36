package com.alza36.service.generation;

import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.TopicInfo;

import java.util.List;

/** Question generator contract. Real implementation: {@link LlmQuestionGenerator}. */
interface QuestionGenerator {

    /** @param avoidPrompts question texts the topic already has; must not be repeated */
    List<QuestionDraft> generate(TopicInfo topic, int count, List<String> avoidPrompts);
}
