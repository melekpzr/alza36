package com.hatirla.catalog;

import java.util.List;
import java.util.UUID;

/** Havuzdaki bir soru. {@code correctAnswer} istemciye asla doğrudan gönderilmez. */
public record Question(
        UUID id,
        UUID topicId,
        QuestionType type,
        int difficulty,
        String prompt,
        List<String> options,
        String correctAnswer,
        String explanation) {
}
