package com.alza36.model.learning;

import com.alza36.model.catalog.Question;
import com.alza36.model.catalog.QuestionType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * The user's question set for one field on one day.
 *
 * @param preparing the set is not full yet because the field's questions are still being generated; ask again in a
 *                  little while and it will be filled up (nothing is answered yet, so nothing is lost)
 * @param outOfCredits the set is not full and no new questions are generated, because the user's AI credits for the
 *                     month are used up
 */
public record DailySet(UUID id, UUID fieldId, String fieldName, LocalDate date, boolean completed, boolean preparing,
                       boolean outOfCredits, List<QuestionView> questions) {

    /**
     * The question as sent to the client. The correct answer and explanation are only included once the
     * question was answered that day ({@code answered} is set), so a reload resumes where the user left off without
     * revealing answers in advance.
     */
    public record QuestionView(UUID id, QuestionType type, int difficulty, String prompt, List<String> options,
                               AnswerResult answered) {

        public static QuestionView of(Question q, AnswerResult answered) {
            return new QuestionView(q.id(), q.type(), q.difficulty(), q.prompt(), q.options(), answered);
        }
    }
}
