package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Kullanıcının o günkü soru seti. Cevaplar içermez. */
public record DailySet(UUID id, LocalDate date, boolean completed, List<QuestionView> questions) {

    /** İstemciye giden soru görünümü: doğru cevap ve açıklama yok. */
    public record QuestionView(UUID id, QuestionType type, int difficulty, String prompt, List<String> options) {

        public static QuestionView of(Question q) {
            return new QuestionView(q.id(), q.type(), q.difficulty(), q.prompt(), q.options());
        }
    }
}
