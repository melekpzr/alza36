package com.alza36.service.learning.internal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/** The daily_set and daily_set_item tables. Each user has one set per field per day. */
@Repository
public class DailySetRepository {

    public record StoredSet(UUID id, LocalDate date, boolean completed, List<UUID> questionIds) {
        public boolean isEmpty() {
            return questionIds.isEmpty();
        }
    }

    private final JdbcClient jdbc;
    private final JdbcTemplate batch;

    DailySetRepository(JdbcClient jdbc, JdbcTemplate batch) {
        this.jdbc = jdbc;
        this.batch = batch;
    }

    public Optional<StoredSet> find(UUID userId, UUID fieldId, LocalDate date) {
        return jdbc.sql("SELECT id, completed FROM daily_set WHERE user_id = :u AND field_id = :f AND set_date = :d")
                .param("u", userId).param("f", fieldId).param("d", date)
                .query((rs, n) -> new StoredSet(rs.getObject("id", UUID.class), date, rs.getBoolean("completed"), List.of()))
                .optional()
                .map(set -> new StoredSet(set.id(), date, set.completed(), items(set.id())));
    }

    /**
     * Inserts the set. If a set already exists for that field and day (a concurrent request) it does nothing and
     * returns empty. ON CONFLICT is used because in PostgreSQL even a caught unique violation invalidates the
     * transaction.
     */
    public Optional<UUID> insert(UUID userId, UUID fieldId, LocalDate date, List<UUID> questionIds) {
        UUID setId = UUID.randomUUID();
        int inserted = jdbc.sql("""
                INSERT INTO daily_set (id, user_id, field_id, set_date) VALUES (:id, :u, :f, :d)
                ON CONFLICT (user_id, field_id, set_date) DO NOTHING
                """)
                .param("id", setId).param("u", userId).param("f", fieldId).param("d", date)
                .update();
        if (inserted == 0) {
            return Optional.empty();
        }
        batch.batchUpdate("INSERT INTO daily_set_item (daily_set_id, question_id, position) VALUES (?, ?, ?)",
                IntStream.range(0, questionIds.size())
                        .mapToObj(i -> new Object[]{setId, questionIds.get(i), i})
                        .toList());
        return Optional.of(setId);
    }

    /**
     * Deletes the day's set if none of its questions is answered yet. Opening a field before its questions were
     * ready leaves an empty or short set; this lets it be filled again the same day once questions arrive.
     */
    public void deleteIfUnanswered(UUID userId, UUID fieldId, LocalDate date) {
        String unanswered = """
                SELECT ds.id FROM daily_set ds
                 WHERE ds.user_id = :u AND ds.field_id = :f AND ds.set_date = :d
                   AND NOT EXISTS (SELECT 1 FROM daily_set_item i
                                     JOIN answer a ON a.user_id = ds.user_id AND a.question_id = i.question_id
                                                  AND a.answered_on = ds.set_date
                                    WHERE i.daily_set_id = ds.id)
                """;
        jdbc.sql("DELETE FROM daily_set_item WHERE daily_set_id IN (" + unanswered + ")")
                .param("u", userId).param("f", fieldId).param("d", date)
                .update();
        jdbc.sql("DELETE FROM daily_set WHERE id IN (" + unanswered + ")")
                .param("u", userId).param("f", fieldId).param("d", date)
                .update();
    }

    /** Marks the user's sets of that day as completed when all their questions are answered. */
    public void markCompletedIfDone(UUID userId, LocalDate date) {
        jdbc.sql("""
                UPDATE daily_set ds SET completed = true
                 WHERE ds.user_id = :u AND ds.set_date = :d AND NOT ds.completed
                   AND NOT EXISTS (
                       SELECT 1 FROM daily_set_item i
                        WHERE i.daily_set_id = ds.id
                          AND NOT EXISTS (
                              SELECT 1 FROM answer a
                               WHERE a.user_id = ds.user_id AND a.question_id = i.question_id
                                 AND a.answered_on = ds.set_date))
                """)
                .param("u", userId).param("d", date)
                .update();
    }

    private List<UUID> items(UUID setId) {
        return jdbc.sql("SELECT question_id FROM daily_set_item WHERE daily_set_id = :s ORDER BY position")
                .param("s", setId)
                .query(UUID.class)
                .list();
    }

    /** Removes the topics' questions from daily sets; the sets themselves stay. */
    public void removeTopicQuestions(Collection<UUID> topicIds) {
        jdbc.sql("DELETE FROM daily_set_item WHERE question_id IN (SELECT id FROM question WHERE topic_id IN (:topics))")
                .param("topics", topicIds)
                .update();
    }

    /** Deletes every daily set of the field, with its items. */
    public void deleteForField(UUID fieldId) {
        jdbc.sql("DELETE FROM daily_set_item WHERE daily_set_id IN (SELECT id FROM daily_set WHERE field_id = :f)")
                .param("f", fieldId)
                .update();
        jdbc.sql("DELETE FROM daily_set WHERE field_id = :f")
                .param("f", fieldId)
                .update();
    }
}
