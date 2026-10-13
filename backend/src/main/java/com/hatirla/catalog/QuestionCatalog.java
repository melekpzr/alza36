package com.hatirla.catalog;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** catalog modülünün dışarıya açık API'si. */
@Service
public class QuestionCatalog {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    QuestionCatalog(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public Optional<Question> find(UUID id) {
        return jdbc.sql("SELECT * FROM question WHERE id = :id")
                .param("id", id)
                .query(this::map)
                .optional();
    }

    public List<Question> findAll(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM question WHERE id IN (:ids)")
                .param("ids", ids)
                .query(this::map)
                .list();
    }

    public Optional<String> topicName(UUID topicId) {
        return jdbc.sql("SELECT name FROM topic WHERE id = :id")
                .param("id", topicId)
                .query(String.class)
                .optional();
    }

    /**
     * AI'ın ürettiği soruyu DRAFT olarak kaydeder. Doğrulama adımından
     * geçmeden (status = VERIFIED) kullanıcıya gösterilmez.
     */
    @Transactional
    public UUID saveDraft(UUID topicId, QuestionType type, int difficulty, String prompt,
                          List<String> options, String correctAnswer, String explanation) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO question (id, topic_id, type, difficulty, prompt, options,
                                      correct_answer, explanation, status)
                VALUES (:id, :topicId, :type, :difficulty, :prompt, CAST(:options AS jsonb),
                        :correctAnswer, :explanation, 'DRAFT')
                """)
                .param("id", id)
                .param("topicId", topicId)
                .param("type", type.name())
                .param("difficulty", difficulty)
                .param("prompt", prompt)
                .param("options", toJson(options))
                .param("correctAnswer", correctAnswer)
                .param("explanation", explanation)
                .update();
        return id;
    }

    /** Kullanıcı "bu soru hatalı" dediğinde. 3 bildirimde soru otomatik olarak kaldırılır. */
    @Transactional
    public void flag(UUID questionId) {
        jdbc.sql("""
                UPDATE question
                   SET flag_count = flag_count + 1,
                       status = CASE WHEN flag_count + 1 >= 3 THEN 'FLAGGED' ELSE status END
                 WHERE id = :id
                """)
                .param("id", questionId)
                .update();
    }

    private Question map(ResultSet rs, int row) throws SQLException {
        return new Question(
                rs.getObject("id", UUID.class),
                rs.getObject("topic_id", UUID.class),
                QuestionType.valueOf(rs.getString("type")),
                rs.getInt("difficulty"),
                rs.getString("prompt"),
                fromJson(rs.getString("options")),
                rs.getString("correct_answer"),
                rs.getString("explanation"));
    }

    private String toJson(List<String> options) {
        if (options == null) {
            return null;
        }
        try {
            return json.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Şıklar JSON'a çevrilemedi", e);
        }
    }

    private List<String> fromJson(String value) {
        if (value == null) {
            return List.of();
        }
        try {
            return json.readValue(value, STRING_LIST);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Bozuk şık verisi: " + value, e);
        }
    }
}
