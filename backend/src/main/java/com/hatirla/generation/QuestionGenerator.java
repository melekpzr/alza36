package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog.TopicInfo;

import java.util.List;

/** Soru üretici sözleşmesi. Gerçek uygulama: {@link LlmQuestionGenerator}. */
public interface QuestionGenerator {

    /**
     * @param avoidPrompts konuda zaten var olan soru metinleri; tekrarlanmamalı
     */
    List<GeneratedQuestion> generate(TopicInfo topic, int count, List<String> avoidPrompts);
}
