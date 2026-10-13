package com.hatirla.catalog;

import java.util.List;

/**
 * Henüz kaydedilmemiş bir soru. AI üreticisinin çıktı biçimi de budur
 * (Spring AI bu kayıttan JSON şeması türetir).
 */
public record QuestionDraft(
        QuestionType type,
        int difficulty,
        String prompt,
        List<String> options,
        String correctAnswer,
        String explanation) {
}
