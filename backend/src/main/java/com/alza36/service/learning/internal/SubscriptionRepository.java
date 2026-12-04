package com.alza36.service.learning.internal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** topic_subscription: the topics the user selected and the level in each. */
@Repository
public class SubscriptionRepository {

    public record Row(UUID topicId, int level, boolean placed) {}

    private final JdbcClient jdbc;
    private final JdbcTemplate batch;

    SubscriptionRepository(JdbcClient jdbc, JdbcTemplate batch) {
        this.jdbc = jdbc;
        this.batch = batch;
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

    /** Makes the selection equal to the given topics: new ones are added (unplaced), removed ones deleted, the rest kept. */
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

    /** Adds topics; does not touch those already selected. */
    public void add(UUID userId, Collection<UUID> topicIds, int level, boolean placed) {
        batch.batchUpdate("""
                INSERT INTO topic_subscription (user_id, topic_id, level, placed)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (user_id, topic_id) DO NOTHING
                """, topicIds.stream().map(topicId -> new Object[]{userId, topicId, level, placed}).toList());
    }

    public void place(UUID userId, UUID topicId, int level) {
        jdbc.sql("UPDATE topic_subscription SET level = :level, placed = true WHERE user_id = :u AND topic_id = :t")
                .param("level", level).param("u", userId).param("t", topicId)
                .update();
    }

    /** Removes the topics from every user's selection. */
    public void deleteForTopics(Collection<UUID> topicIds) {
        jdbc.sql("DELETE FROM topic_subscription WHERE topic_id IN (:topics)")
                .param("topics", topicIds)
                .update();
    }

    /** A replaced topic starts over: every subscriber is back at the given level, without a placement quiz. */
    public void restartLevel(Collection<UUID> topicIds, int level) {
        jdbc.sql("UPDATE topic_subscription SET level = :level, placed = true WHERE topic_id IN (:topics)")
                .param("level", level).param("topics", topicIds)
                .update();
    }
}
