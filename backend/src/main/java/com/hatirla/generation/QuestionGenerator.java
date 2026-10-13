package com.hatirla.generation;

import java.util.List;

/**
 * Soru üretici sözleşmesi. Şimdilik {@link LoggingQuestionGenerator} var;
 * sonraki adımda Spring AI ile gerçek bir LLM uygulaması gelecek.
 */
public interface QuestionGenerator {

    List<GeneratedQuestion> generate(String topicName, int count);
}
