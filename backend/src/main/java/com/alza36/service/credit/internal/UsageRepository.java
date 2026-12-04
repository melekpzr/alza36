package com.alza36.service.credit.internal;

import com.alza36.model.credit.AiPurpose;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/** The ai_usage table: one row per LLM call with its cost. */
@Repository
public class UsageRepository {

    private final JdbcClient jdbc;

    UsageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void save(UUID userId, AiPurpose purpose, String model, long inputTokens, long outputTokens,
                     BigDecimal costUsd) {
        jdbc.sql("""
                INSERT INTO ai_usage (id, user_id, purpose, model, input_tokens, output_tokens, cost_usd)
                VALUES (:id, :u, :purpose, :model, :input, :output, :cost)
                """)
                .param("id", UUID.randomUUID()).param("u", userId)
                .param("purpose", purpose == null ? null : purpose.name())
                .param("model", model).param("input", inputTokens).param("output", outputTokens)
                .param("cost", costUsd)
                .update();
    }

    /** US dollars charged to the user since the given moment. */
    public BigDecimal spentSince(UUID userId, Instant since) {
        return jdbc.sql("SELECT COALESCE(sum(cost_usd), 0) FROM ai_usage WHERE user_id = :u AND created_at >= :since")
                .param("u", userId).param("since", Timestamp.from(since))
                .query(BigDecimal.class)
                .single();
    }
}
