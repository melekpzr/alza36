package com.hatirla.tutoring.internal;

import com.hatirla.tutoring.ChatTurn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Kullanıcının bir soru hakkındaki takip sohbeti. */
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

    public void append(UUID userId, UUID questionId, ChatTurn turn) {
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
}
