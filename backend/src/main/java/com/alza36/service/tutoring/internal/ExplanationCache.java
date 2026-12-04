package com.alza36.service.tutoring.internal;

import com.alza36.model.tutoring.Depth;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Generated explanations. Key: (question, depth, the user's normalised answer).
 * A question has only a few options, so the cache stays small, while each explanation addresses the user's
 * particular mistake.
 */
@Repository
public class ExplanationCache {

    private final JdbcClient jdbc;

    ExplanationCache(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> find(UUID questionId, Depth depth, String answerKey) {
        return jdbc.sql("SELECT content FROM explanation WHERE question_id = :q AND depth = :d AND answer_key = :k")
                .param("q", questionId).param("d", depth.name()).param("k", answerKey)
                .query(String.class)
                .optional();
    }

    /**
     * Saves and returns the stored text. If two users asked for the same explanation at the same time, the first
     * one saved wins, so everybody sees the same text.
     */
    public String save(UUID questionId, Depth depth, String answerKey, String content) {
        jdbc.sql("""
                INSERT INTO explanation (question_id, depth, answer_key, content)
                VALUES (:q, :d, :k, :c)
                ON CONFLICT (question_id, depth, answer_key) DO NOTHING
                """)
                .param("q", questionId).param("d", depth.name()).param("k", answerKey).param("c", content)
                .update();
        return find(questionId, depth, answerKey).orElse(content);
    }

    public void deleteForTopics(Collection<UUID> topicIds) {
        jdbc.sql("DELETE FROM explanation WHERE question_id IN (SELECT id FROM question WHERE topic_id IN (:topics))")
                .param("topics", topicIds)
                .update();
    }
}
