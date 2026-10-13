package com.hatirla.generation;

import com.hatirla.catalog.QuestionType;

import java.util.List;

/** Bir üreticinin (LLM) döndürdüğü ham soru. */
public record GeneratedQuestion(
        QuestionType type,
        int difficulty,
        String prompt,
        List<String> options,
        String correctAnswer,
        String explanation) {
}
