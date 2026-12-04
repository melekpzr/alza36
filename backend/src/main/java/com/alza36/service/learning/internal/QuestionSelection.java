package com.alza36.service.learning.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Candidate questions for the daily set.
 *
 * <p>Note: these queries read the catalog's question table directly. A practical shortcut in a single
 * application; if learning becomes a separate service, move them to a catalog API or to a local copy of the
 * questions fed by events.
 */
@Repository
public class QuestionSelection {

    /** For now only auto-gradable questions are shown (until open-ended grading exists). */
    private static final String ANSWERABLE = "q.status = 'VERIFIED' AND q.type IN ('MULTIPLE_CHOICE', 'TRUE_FALSE')";

    public record TopicStock(UUID topicId, int unseen) {}

    private final JdbcClient jdbc;

    QuestionSelection(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Due reviews in the field's still-selected topics; the most overdue first. */
    public List<UUID> dueReviews(UUID userId, UUID fieldId, LocalDate today, int limit) {
        return jdbc.sql("""
                SELECT r.question_id FROM review_item r
                  JOIN question q ON q.id = r.question_id AND %s
                  JOIN topic t ON t.id = q.topic_id AND t.field_id = :f
                  JOIN topic_subscription ts ON ts.topic_id = q.topic_id AND ts.user_id = r.user_id
                 WHERE r.user_id = :u AND r.due_date <= :today
                 ORDER BY r.due_date
                 LIMIT :limit
                """.formatted(ANSWERABLE))
                .param("u", userId).param("f", fieldId).param("today", today).param("limit", limit)
                .query(UUID.class)
                .list();
    }

    /** Questions never seen in the field, closest to the user's level in that topic. */
    public List<UUID> unseen(UUID userId, UUID fieldId, int limit) {
        return jdbc.sql("""
                SELECT q.id FROM question q
                  JOIN topic t ON t.id = q.topic_id AND t.field_id = :f
                  JOIN topic_subscription ts ON ts.topic_id = q.topic_id AND ts.user_id = :u
                 WHERE %s
                   AND NOT EXISTS (SELECT 1 FROM review_item r WHERE r.user_id = :u AND r.question_id = q.id)
                 ORDER BY abs(q.difficulty - ts.level), random()
                 LIMIT :limit
                """.formatted(ANSWERABLE))
                .param("u", userId).param("f", fieldId).param("limit", limit)
                .query(UUID.class)
                .list();
    }

    /**
     * One question for the placement quiz from a topic, closest to the target difficulty and unseen by the user.
     * {@code exclude} are the questions already picked for the same quiz; to skip those too,
     * {@code exclude.size() + 1} candidates are fetched and the first suitable one is chosen.
     */
    public Optional<UUID> placementProbe(UUID userId, UUID topicId, int targetDifficulty, Collection<UUID> exclude) {
        return jdbc.sql("""
                SELECT q.id FROM question q
                 WHERE q.topic_id = :t AND %s
                   AND NOT EXISTS (SELECT 1 FROM review_item r WHERE r.user_id = :u AND r.question_id = q.id)
                 ORDER BY abs(q.difficulty - :target), random()
                 LIMIT :n
                """.formatted(ANSWERABLE))
                .param("t", topicId).param("u", userId).param("target", targetDifficulty)
                .param("n", exclude.size() + 1)
                .query(UUID.class)
                .list().stream()
                .filter(id -> !exclude.contains(id))
                .findFirst();
    }

    /** Number of verified questions the user has not seen, in every subscribed topic of the field. */
    public List<TopicStock> unseenStock(UUID userId, UUID fieldId) {
        return jdbc.sql("""
                SELECT ts.topic_id,
                       count(q.id) FILTER (WHERE r.question_id IS NULL) AS unseen
                  FROM topic_subscription ts
                  JOIN topic t ON t.id = ts.topic_id AND t.field_id = :f
                  LEFT JOIN question q ON q.topic_id = ts.topic_id AND %s
                  LEFT JOIN review_item r ON r.question_id = q.id AND r.user_id = ts.user_id
                 WHERE ts.user_id = :u
                 GROUP BY ts.topic_id
                """.formatted(ANSWERABLE))
                .param("u", userId).param("f", fieldId)
                .query((rs, n) -> new TopicStock(rs.getObject("topic_id", UUID.class), rs.getInt("unseen")))
                .list();
    }
}
