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

    /** Soru hâlâ doğrulama bekliyorsa döner. */
    public Optional<Question> findDraft(UUID id) {
        return jdbc.sql("SELECT * FROM question WHERE id = :id AND status = 'DRAFT'")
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

    /** Soru üretirken LLM'e verilecek bağlam: "Mikroservis Mimarisi / Saga Pattern". */
    public record TopicInfo(UUID topicId, String fieldName, String topicName) {}

    public Optional<TopicInfo> topicInfo(UUID topicId) {
        return jdbc.sql("""
                SELECT t.id, f.name AS field_name, t.name AS topic_name
                  FROM topic t JOIN field f ON f.id = t.field_id
                 WHERE t.id = :id
                """)
                .param("id", topicId)
                .query((rs, n) -> new TopicInfo(rs.getObject("id", UUID.class),
                        rs.getString("field_name"), rs.getString("topic_name")))
                .optional();
    }

    /** Konudaki mevcut soru metinleri; LLM'e "bunları tekrar sorma" diye verilir. */
    public List<String> recentPrompts(UUID topicId, int limit) {
        return jdbc.sql("""
                SELECT prompt FROM question
                 WHERE topic_id = :t AND status IN ('DRAFT', 'VERIFIED')
                 ORDER BY created_at DESC LIMIT :limit
                """)
                .param("t", topicId).param("limit", limit)
                .query(String.class)
                .list();
    }

    /**
     * Konu için üretim hakkını atomik olarak alır. Son {@code cooldownMinutes} içinde
     * başka bir istek aldıysa false döner. Böylece stok azken her set oluşturmada
     * yeni bir üretim işi kuyruğa girmez.
     */
    @Transactional
    public boolean tryClaimGeneration(UUID topicId, int cooldownMinutes) {
        return jdbc.sql("""
                UPDATE topic SET last_generation_requested_at = now()
                 WHERE id = :id
                   AND (last_generation_requested_at IS NULL
                        OR last_generation_requested_at < now() - make_interval(mins => :cd))
                """)
                .param("id", topicId).param("cd", cooldownMinutes)
                .update() == 1;
    }

    /** Taslağı onaylar. Yalnızca hâlâ DRAFT ise değişir; aynı mesaj iki kez işlense de sorun olmaz. */
    @Transactional
    public boolean verify(UUID questionId, String note) {
        return setReviewOutcome(questionId, "VERIFIED", note);
    }

    @Transactional
    public boolean reject(UUID questionId, String reason) {
        return setReviewOutcome(questionId, "REJECTED", reason);
    }

    private boolean setReviewOutcome(UUID questionId, String status, String note) {
        return jdbc.sql("UPDATE question SET status = :s, review_note = :n WHERE id = :id AND status = 'DRAFT'")
                .param("s", status).param("n", note).param("id", questionId)
                .update() == 1;
    }

    /** Bir günden uzun süredir doğrulanamamış taslakları (ör. sürekli DLQ'ya düşenler) reddeder. */
    @Transactional
    public int expireDrafts(int olderThanHours) {
        return jdbc.sql("""
                UPDATE question SET status = 'REJECTED', review_note = 'doğrulama zaman aşımı'
                 WHERE status = 'DRAFT' AND created_at < now() - make_interval(hours => :h)
                """)
                .param("h", olderThanHours)
                .update();
    }

    /** Doğrulama kuyruğuna ulaşamamış, takılı kalmış taslaklar. */
    public List<UUID> staleDrafts(int olderThanMinutes, int limit) {
        return jdbc.sql("""
                SELECT id FROM question
                 WHERE status = 'DRAFT' AND created_at < now() - make_interval(mins => :m)
                 ORDER BY created_at LIMIT :limit
                """)
                .param("m", olderThanMinutes).param("limit", limit)
                .query(UUID.class)
                .list();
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
