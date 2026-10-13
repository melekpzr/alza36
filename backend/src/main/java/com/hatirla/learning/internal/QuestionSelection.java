package com.hatirla.learning.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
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

    public record TopicStock(UUID topicId, int unseen) {}

    private final JdbcClient jdbc;

    QuestionSelection(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Tekrar zamanı gelmiş sorular, en çok geciken önce. */
    public List<UUID> dueReviews(UUID userId, LocalDate today, int limit) {
        return jdbc.sql("""
                SELECT r.question_id FROM review_item r
                  JOIN question q ON q.id = r.question_id AND q.status = 'VERIFIED'
                 WHERE r.user_id = :u AND r.due_date <= :today
                 ORDER BY r.due_date
                 LIMIT :limit
                """)
                .param("u", userId).param("today", today).param("limit", limit)
                .query(UUID.class)
                .list();
    }

    /** Hiç görülmemiş, kullanıcının seviyesine en yakın doğrulanmış sorular. */
    public List<UUID> unseen(UUID userId, int limit) {
        return jdbc.sql("""
                SELECT q.id FROM question q
                  JOIN topic_subscription ts ON ts.topic_id = q.topic_id AND ts.user_id = :u
                 WHERE q.status = 'VERIFIED'
                   AND NOT EXISTS (SELECT 1 FROM review_item r WHERE r.user_id = :u AND r.question_id = q.id)
                 ORDER BY abs(q.difficulty - ts.level), random()
                 LIMIT :limit
                """)
                .param("u", userId).param("limit", limit)
                .query(UUID.class)
                .list();
    }

    /** Kullanıcının abone olduğu her konuda görmediği doğrulanmış soru sayısı. */
    public List<TopicStock> unseenStock(UUID userId) {
        return jdbc.sql("""
                SELECT ts.topic_id,
                       count(q.id) FILTER (WHERE r.question_id IS NULL) AS unseen
                  FROM topic_subscription ts
                  LEFT JOIN question q ON q.topic_id = ts.topic_id AND q.status = 'VERIFIED'
                  LEFT JOIN review_item r ON r.question_id = q.id AND r.user_id = ts.user_id
                 WHERE ts.user_id = :u
                 GROUP BY ts.topic_id
                """)
                .param("u", userId)
                .query((rs, n) -> new TopicStock(rs.getObject("topic_id", UUID.class), rs.getInt("unseen")))
                .list();
    }
}
