package com.hatirla.learning.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** daily_set ve daily_set_item tabloları. Her kullanıcının her alan için günde bir seti olur. */
@Repository
public class DailySetRepository {

    public record StoredSet(UUID id, LocalDate date, boolean completed, List<UUID> questionIds) {
        public boolean isEmpty() {
            return questionIds.isEmpty();
        }
    }

    private final JdbcClient jdbc;

    DailySetRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<StoredSet> find(UUID userId, UUID fieldId, LocalDate date) {
        return jdbc.sql("SELECT id, completed FROM daily_set WHERE user_id = :u AND field_id = :f AND set_date = :d")
                .param("u", userId).param("f", fieldId).param("d", date)
                .query((rs, n) -> new StoredSet(rs.getObject("id", UUID.class), date, rs.getBoolean("completed"), List.of()))
                .optional()
                .map(set -> new StoredSet(set.id(), date, set.completed(), items(set.id())));
    }

    /**
     * Seti ekler. Aynı gün aynı alan için set zaten varsa (eşzamanlı istek) hiçbir şey yapmaz ve
     * boş döner. ON CONFLICT kullanıyoruz çünkü PostgreSQL'de yakalanan bir unique ihlali bile
     * transaction'ı geçersiz kılar.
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
        for (int i = 0; i < questionIds.size(); i++) {
            jdbc.sql("INSERT INTO daily_set_item (daily_set_id, question_id, position) VALUES (:s, :q, :p)")
                    .param("s", setId).param("q", questionIds.get(i)).param("p", i)
                    .update();
        }
        return Optional.of(setId);
    }

    /**
     * Boş seti siler. Alanın soruları henüz hazır değilken açıldıysa o gün için boş bir set
     * oluşmuştur; sorular gelince aynı gün yeniden doldurulabilsin.
     */
    public void deleteIfEmpty(UUID userId, UUID fieldId, LocalDate date) {
        jdbc.sql("""
                DELETE FROM daily_set ds
                 WHERE ds.user_id = :u AND ds.field_id = :f AND ds.set_date = :d
                   AND NOT EXISTS (SELECT 1 FROM daily_set_item i WHERE i.daily_set_id = ds.id)
                """)
                .param("u", userId).param("f", fieldId).param("d", date)
                .update();
    }

    /** Kullanıcının o günkü setlerinden, tüm soruları cevaplanmış olanları tamamlandı işaretler. */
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
}
