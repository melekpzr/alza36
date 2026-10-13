package com.hatirla.learning.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * learning modülünün veri erişimi.
 *
 * <p>Not: Yeni soru seçimi için question/topic tablolarını okuyan bir JOIN var.
 * Monolitte bu pratik bir kısayol; learning servisi ayrıldığında bu sorgu
 * catalog'un API'sine ya da learning tarafındaki bir soru kopyasına (olaylarla
 * beslenen) taşınmalı.
 */
@Repository
public class LearningRepository {

    private final JdbcClient jdbc;

    LearningRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ---------- günlük set ----------

    public record StoredSet(UUID id, LocalDate date, boolean completed, List<UUID> questionIds) {}

    public Optional<StoredSet> findSet(UUID userId, LocalDate date) {
        return jdbc.sql("SELECT id, completed FROM daily_set WHERE user_id = :u AND set_date = :d")
                .param("u", userId)
                .param("d", date)
                .query((rs, n) -> new StoredSet(
                        rs.getObject("id", UUID.class), date, rs.getBoolean("completed"), List.of()))
                .optional()
                .map(set -> new StoredSet(set.id(), date, set.completed(), setItems(set.id())));
    }

    private List<UUID> setItems(UUID setId) {
        return jdbc.sql("SELECT question_id FROM daily_set_item WHERE daily_set_id = :s ORDER BY position")
                .param("s", setId)
                .query(UUID.class)
                .list();
    }

    /**
     * Seti ekler. Aynı gün için set zaten varsa (eşzamanlı istek) hiçbir şey yapmaz
     * ve boş döner. ON CONFLICT kullanıyoruz çünkü PostgreSQL'de yakalanan bir
     * unique-ihlali bile transaction'ı geçersiz kılar.
     */
    public Optional<UUID> insertSet(UUID userId, LocalDate date, List<UUID> questionIds) {
        UUID setId = UUID.randomUUID();
        int inserted = jdbc.sql("""
                INSERT INTO daily_set (id, user_id, set_date) VALUES (:id, :u, :d)
                ON CONFLICT (user_id, set_date) DO NOTHING
                """)
                .param("id", setId).param("u", userId).param("d", date)
                .update();
        if (inserted == 0) {
            return Optional.empty();
        }
        for (int i = 0; i < questionIds.size(); i++) {
            jdbc.sql("INSERT INTO daily_set_item (daily_set_id, question_id, position) VALUES (:s, :q, :p)")
                    .param("s", setId).param("q", questionIds.get(i)).param("p", i)
                    .update();
        }
        return Optional.of(setId);
    }

    /** Set içindeki her soru cevaplandıysa seti tamamlandı işaretler. */
    public void markCompletedIfDone(UUID userId, LocalDate date) {
        jdbc.sql("""
                UPDATE daily_set ds SET completed = true
                 WHERE ds.user_id = :u AND ds.set_date = :d
                   AND NOT EXISTS (
                       SELECT 1 FROM daily_set_item i
                        WHERE i.daily_set_id = ds.id
                          AND NOT EXISTS (
                              SELECT 1 FROM answer a
                               WHERE a.user_id = ds.user_id AND a.question_id = i.question_id
                                 AND a.answered_at::date >= ds.set_date))
                """)
                .param("u", userId).param("d", date)
                .update();
    }

    // ---------- soru seçimi ----------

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

    /** Hiç görülmemiş, seviyeye en yakın doğrulanmış sorular. */
    public List<UUID> newQuestions(UUID userId, int limit) {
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

    public record TopicStock(UUID topicId, int unseen) {}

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

    // ---------- tekrar durumu ve cevaplar ----------

    public record TodaysAnswer(UUID questionId, String givenAnswer, boolean correct, LocalDate nextReview) {}

    /**
     * Verilen sorulara {@code date} gününde verilmiş ilk cevaplar.
     * Not: answered_at::date veritabanı saat dilimine göre hesaplanır; kullanıcı saat dilimine
     * göre gün sınırı, Google girişiyle birlikte kullanıcı profili geldiğinde düzeltilecek.
     */
    public Map<UUID, TodaysAnswer> todaysAnswers(UUID userId, LocalDate date, Collection<UUID> questionIds) {
        if (questionIds.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql("""
                SELECT DISTINCT ON (a.question_id) a.question_id, a.given_answer, a.correct, r.due_date
                  FROM answer a
                  JOIN review_item r ON r.user_id = a.user_id AND r.question_id = a.question_id
                 WHERE a.user_id = :u AND a.question_id IN (:ids) AND a.answered_at::date >= :d
                 ORDER BY a.question_id, a.answered_at
                """)
                .param("u", userId).param("ids", questionIds).param("d", date)
                .query((rs, n) -> new TodaysAnswer(
                        rs.getObject("question_id", UUID.class),
                        rs.getString("given_answer"),
                        rs.getBoolean("correct"),
                        rs.getObject("due_date", LocalDate.class)))
                .list().stream()
                .collect(Collectors.toMap(TodaysAnswer::questionId, Function.identity()));
    }

    public Optional<ReviewState> findReview(UUID userId, UUID questionId) {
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

    public void saveReview(UUID userId, UUID questionId, ReviewState s) {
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

    public void insertAnswer(UUID userId, UUID questionId, String given, boolean correct, int quality) {
        jdbc.sql("""
                INSERT INTO answer (id, user_id, question_id, given_answer, correct, quality)
                VALUES (:id, :u, :q, :given, :correct, :quality)
                """)
                .param("id", UUID.randomUUID()).param("u", userId).param("q", questionId)
                .param("given", given).param("correct", correct).param("quality", quality)
                .update();
    }
}
