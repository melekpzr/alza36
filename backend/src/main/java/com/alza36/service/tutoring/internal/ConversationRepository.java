package com.alza36.service.tutoring.internal;

import com.alza36.model.tutoring.ChatTurn;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** The user's follow-up conversation about a question. */
@Repository
public class ConversationRepository {

    private static final RowMapper<ChatTurn> TURN = (rs, n) ->
            new ChatTurn(ChatTurn.Role.valueOf(rs.getString("role")), rs.getString("content"));

    private final JdbcClient jdbc;

    ConversationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ChatTurn> turns(UUID userId, UUID questionId) {
        return jdbc.sql("""
                SELECT role, content FROM tutor_message
                 WHERE user_id = :u AND question_id = :q
                 ORDER BY seq
                """)
                .param("u", userId).param("q", questionId)
                .query(TURN)
                .list();
    }

    /** Son {@code limit} mesaj, eskiden yeniye. */
    public List<ChatTurn> recentTurns(UUID userId, UUID questionId, int limit) {
        List<ChatTurn> newestFirst = jdbc.sql("""
                SELECT role, content FROM tutor_message
                 WHERE user_id = :u AND question_id = :q
                 ORDER BY seq DESC LIMIT :limit
                """)
                .param("u", userId).param("q", questionId).param("limit", limit)
                .query(TURN)
                .list();
        List<ChatTurn> oldestFirst = new ArrayList<>(newestFirst);
        Collections.reverse(oldestFirst);
        return oldestFirst;
    }

    /** The user's question and the tutor's answer are saved together; neither stays without the other. */
    @Transactional
    public void appendExchange(UUID userId, UUID questionId, ChatTurn question, ChatTurn answer) {
        append(userId, questionId, question);
        append(userId, questionId, answer);
    }

    private void append(UUID userId, UUID questionId, ChatTurn turn) {
        jdbc.sql("""
                INSERT INTO tutor_message (user_id, question_id, role, content)
                VALUES (:u, :q, :role, :content)
                """)
                .param("u", userId).param("q", questionId)
                .param("role", turn.role().name()).param("content", turn.text())
                .update();
    }

    public int countUserMessagesSince(UUID userId, Instant since) {
        return jdbc.sql("SELECT count(*) FROM tutor_message WHERE user_id = :u AND role = 'USER' AND created_at >= :since")
                .param("u", userId).param("since", Timestamp.from(since))
                .query(Integer.class)
                .single();
    }

    public void deleteForTopics(Collection<UUID> topicIds) {
        jdbc.sql("DELETE FROM tutor_message WHERE question_id IN (SELECT id FROM question WHERE topic_id IN (:topics))")
                .param("topics", topicIds)
                .update();
    }
}
