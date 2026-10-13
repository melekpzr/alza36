package com.hatirla.learning;

import com.hatirla.catalog.QuestionType;

import java.util.List;
import java.util.UUID;

/** Seviye testi. Boşsa test edilecek konu (ya da konularda soru) yok demektir. */
public record PlacementQuiz(List<Question> questions) {

    /** Testteki bir soru. Zorluk ve doğru cevap istemciye gönderilmez. */
    public record Question(UUID id, UUID topicId, String topicName, QuestionType type, String prompt,
                           List<String> options) {}
}
