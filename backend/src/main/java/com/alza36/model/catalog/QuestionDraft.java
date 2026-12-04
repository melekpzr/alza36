package com.alza36.model.catalog;

import java.util.List;

/**
 * A question not saved yet. Also the output format of the AI generator (Spring AI derives a JSON schema from it).
 */
public record QuestionDraft(
        QuestionType type,
        int difficulty,
        String prompt,
        List<String> options,
        String correctAnswer,
        String explanation) {
}
