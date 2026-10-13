package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog.TopicInfo;
import com.hatirla.catalog.QuestionDraft;

import java.util.List;

/** Soru üretici sözleşmesi. Gerçek uygulama: {@link LlmQuestionGenerator}. */
interface QuestionGenerator {

    /** @param avoidPrompts konuda zaten var olan soru metinleri; tekrarlanmamalı */
    List<QuestionDraft> generate(TopicInfo topic, int count, List<String> avoidPrompts);
}
