package com.hatirla.learning;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Kullanıcının bir alandaki o günkü soru seti. */
public record DailySet(UUID id, UUID fieldId, String fieldName, LocalDate date, boolean completed,
                       List<QuestionView> questions) {

    /**
     * İstemciye giden soru görünümü. Doğru cevap ve açıklama yalnızca soru o gün
     * cevaplandıysa ({@code answered} dolu) gönderilir; böylece sayfa yenilense de
     * kullanıcı kaldığı yerden devam eder ama cevabı önceden göremez.
     */
    public record QuestionView(UUID id, QuestionType type, int difficulty, String prompt, List<String> options,
                               AnswerResult answered) {

        static QuestionView of(Question q, AnswerResult answered) {
            return new QuestionView(q.id(), q.type(), q.difficulty(), q.prompt(), q.options(), answered);
        }
    }
}
