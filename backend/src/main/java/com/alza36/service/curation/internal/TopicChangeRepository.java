package com.alza36.service.curation.internal;

import com.alza36.model.curation.TopicVerdict;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/** topic_change: every topic replacement request with its verdict; the daily allowance is counted from it. */
@Repository
public class TopicChangeRepository {

    private final JdbcClient jdbc;

    TopicChangeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void save(UUID userId, UUID topicId, String oldName, String request, TopicVerdict verdict) {
        jdbc.sql("""
                INSERT INTO topic_change (id, user_id, topic_id, old_name, request, verdict, new_name)
                VALUES (:id, :u, :t, :old, :request, :verdict, :name)
                """)
                .param("id", UUID.randomUUID()).param("u", userId).param("t", topicId).param("old", oldName)
                .param("request", request).param("verdict", verdict.verdict().name()).param("name", verdict.name())
                .update();
    }

    public int countSince(UUID userId, Instant since) {
        return jdbc.sql("SELECT count(*) FROM topic_change WHERE user_id = :u AND created_at >= :since")
                .param("u", userId).param("since", Timestamp.from(since))
                .query(Integer.class)
                .single();
    }
}
