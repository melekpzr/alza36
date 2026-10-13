package com.hatirla.learning.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Günlük set için aday sorular.
 *
 * <p>Not: Bu sorgular catalog'un question tablosunu doğrudan okur. Monolitte pratik bir
 * kısayol; learning ayrı bir servise çıktığında catalog'un API'sine ya da olaylarla
 * beslenen yerel bir soru kopyasına taşınmalı.
 */
@Repository
public class QuestionSelection {

    /** Şimdilik yalnızca otomatik puanlanabilen sorular gösterilir (açık uçlu puanlama gelene kadar). */
    private static final String ANSWERABLE = "q.status = 'VERIFIED' AND q.type IN ('MULTIPLE_CHOICE', 'TRUE_FALSE')";

    public record TopicStock(UUID topicId, int unseen) {}

    private final JdbcClient jdbc;

    QuestionSelection(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Alanın hâlâ seçili konularındaki, tekrar zamanı gelmiş sorular; en çok geciken önce. */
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

    /** Alanda hiç görülmemiş, kullanıcının o konudaki seviyesine en yakın sorular. */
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
     * Seviye testi için bir konudan, hedef zorluğa en yakın ve kullanıcının görmediği bir soru.
     * {@code exclude} aynı testte daha önce seçilmiş sorulardır; bunları da atlayabilmek için
     * {@code exclude.size() + 1} aday çekilir, ilk uygun olan seçilir.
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

    /** Kullanıcının abone olduğu her konuda görmediği doğrulanmış soru sayısı. */
    public List<TopicStock> unseenStock(UUID userId) {
        return jdbc.sql("""
                SELECT ts.topic_id,
                       count(q.id) FILTER (WHERE r.question_id IS NULL) AS unseen
                  FROM topic_subscription ts
                  LEFT JOIN question q ON q.topic_id = ts.topic_id AND %s
                  LEFT JOIN review_item r ON r.question_id = q.id AND r.user_id = ts.user_id
                 WHERE ts.user_id = :u
                 GROUP BY ts.topic_id
                """.formatted(ANSWERABLE))
                .param("u", userId)
                .query((rs, n) -> new TopicStock(rs.getObject("topic_id", UUID.class), rs.getInt("unseen")))
                .list();
    }
}
