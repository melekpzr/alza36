package com.alza36.service.learning.internal;

import com.alza36.model.learning.ReviewState;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Answers (answer) and the review state of each question (review_item). */
@Repository
public class ReviewRepository {

    /** The first answer to a question on a given day and the review date set by that answer. */
    public record DayAnswer(UUID questionId, String givenAnswer, boolean correct, LocalDate nextReview) {}

    private final JdbcClient jdbc;

    ReviewRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<ReviewState> findState(UUID userId, UUID questionId) {
        return jdbc.sql("""
                SELECT ease_factor, interval_days, repetitions, due_date
                  FROM review_item WHERE user_id = :u AND question_id = :q
                """)
                .param("u", userId).param("q", questionId)
                .query((rs, n) -> new ReviewState(
                        rs.getDouble("ease_factor"),
                        rs.getInt("interval_days"),
                        rs.getInt("repetitions"),
                        rs.getObject("due_date", LocalDate.class)))
                .optional();
    }

    public void saveState(UUID userId, UUID questionId, ReviewState s) {
        jdbc.sql("""
                INSERT INTO review_item (user_id, question_id, ease_factor, interval_days, repetitions, due_date)
                VALUES (:u, :q, :ef, :iv, :rep, :due)
                ON CONFLICT (user_id, question_id) DO UPDATE
                   SET ease_factor = EXCLUDED.ease_factor,
                       interval_days = EXCLUDED.interval_days,
                       repetitions = EXCLUDED.repetitions,
                       due_date = EXCLUDED.due_date
                """)
                .param("u", userId).param("q", questionId)
                .param("ef", s.easeFactor()).param("iv", s.intervalDays())
                .param("rep", s.repetitions()).param("due", s.dueDate())
                .update();
    }

    /**
     * Saves the answer. A second answer to the same question on the same day (a double click, a network retry)
     * hits the unique constraint and returns false; the caller uses the first result.
     */
    public boolean insertAnswer(UUID userId, UUID questionId, LocalDate day, String given, boolean correct, int quality) {
        return jdbc.sql("""
                INSERT INTO answer (id, user_id, question_id, answered_on, given_answer, correct, quality)
                VALUES (:id, :u, :q, :day, :given, :correct, :quality)
                ON CONFLICT (user_id, question_id, answered_on) DO NOTHING
                """)
                .param("id", UUID.randomUUID()).param("u", userId).param("q", questionId).param("day", day)
                .param("given", given).param("correct", correct).param("quality", quality)
                .update() == 1;
    }

    public Map<UUID, DayAnswer> answersOn(UUID userId, LocalDate day, Collection<UUID> questionIds) {
        if (questionIds.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql("""
                SELECT a.question_id, a.given_answer, a.correct, r.due_date
                  FROM answer a
                  JOIN review_item r ON r.user_id = a.user_id AND r.question_id = a.question_id
                 WHERE a.user_id = :u AND a.answered_on = :day AND a.question_id IN (:ids)
                """)
                .param("u", userId).param("day", day).param("ids", questionIds)
                .query((rs, n) -> new DayAnswer(
                        rs.getObject("question_id", UUID.class),
                        rs.getString("given_answer"),
                        rs.getBoolean("correct"),
                        rs.getObject("due_date", LocalDate.class)))
                .list().stream()
                .collect(Collectors.toMap(DayAnswer::questionId, Function.identity()));
    }

    /** The user's latest answer to this question (empty if never answered). */
    public Optional<String> lastAnswer(UUID userId, UUID questionId) {
        return jdbc.sql("""
                SELECT given_answer FROM answer
                 WHERE user_id = :u AND question_id = :q
                 ORDER BY answered_at DESC LIMIT 1
                """)
                .param("u", userId).param("q", questionId)
                .query(String.class)
                .optional();
    }

    /** Deletes the answers and review plans of the topics' questions (all users). */
    public void deleteForTopics(Collection<UUID> topicIds) {
        jdbc.sql("DELETE FROM answer WHERE question_id IN (SELECT id FROM question WHERE topic_id IN (:topics))")
                .param("topics", topicIds)
                .update();
        jdbc.sql("DELETE FROM review_item WHERE question_id IN (SELECT id FROM question WHERE topic_id IN (:topics))")
                .param("topics", topicIds)
                .update();
    }
}
