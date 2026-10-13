package com.hatirla.learning.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** topic_subscription: kullanıcının seçtiği konular ve her konudaki seviyesi. */
@Repository
public class SubscriptionRepository {

    public record Row(UUID topicId, int level, boolean placed) {}

    private final JdbcClient jdbc;

    SubscriptionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Row> all(UUID userId) {
        return jdbc.sql("SELECT topic_id, level, placed FROM topic_subscription WHERE user_id = :u")
                .param("u", userId)
                .query((rs, n) -> new Row(rs.getObject("topic_id", UUID.class), rs.getInt("level"), rs.getBoolean("placed")))
                .list();
    }

    public List<UUID> unplaced(UUID userId) {
        return jdbc.sql("SELECT topic_id FROM topic_subscription WHERE user_id = :u AND NOT placed")
                .param("u", userId)
                .query(UUID.class)
                .list();
    }

    /** Seçimi verilen konularla eşitler: yeniler eklenir (seviyesiz), çıkarılanlar silinir, kalanlar korunur. */
    public void replace(UUID userId, Collection<UUID> topicIds, int defaultLevel) {
        if (topicIds.isEmpty()) {
            jdbc.sql("DELETE FROM topic_subscription WHERE user_id = :u").param("u", userId).update();
            return;
        }
        jdbc.sql("DELETE FROM topic_subscription WHERE user_id = :u AND topic_id NOT IN (:ids)")
                .param("u", userId).param("ids", topicIds)
                .update();
        add(userId, topicIds, defaultLevel, false);
    }

    /** Konuları ekler; zaten seçili olanlara dokunmaz. */
    public void add(UUID userId, Collection<UUID> topicIds, int level, boolean placed) {
        for (UUID topicId : topicIds) {
            jdbc.sql("""
                    INSERT INTO topic_subscription (user_id, topic_id, level, placed)
                    VALUES (:u, :t, :level, :placed)
                    ON CONFLICT (user_id, topic_id) DO NOTHING
                    """)
                    .param("u", userId).param("t", topicId).param("level", level).param("placed", placed)
                    .update();
        }
    }

    public void place(UUID userId, UUID topicId, int level) {
        jdbc.sql("UPDATE topic_subscription SET level = :level, placed = true WHERE user_id = :u AND topic_id = :t")
                .param("level", level).param("u", userId).param("t", topicId)
                .update();
    }
}
