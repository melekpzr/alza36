package com.hatirla.catalog;

import com.hatirla.catalog.internal.QuestionRows;
import com.hatirla.shared.error.NotFoundException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** catalog modülünün okuma API'si: sorular ve konular. */
@Service
public class QuestionCatalog {

    /** Soru üretirken ve anlatırken LLM'e verilecek bağlam: "Mikroservis Mimarisi / Saga Pattern". */
    public record TopicInfo(UUID topicId, String fieldName, String topicName) {}

    private final JdbcClient jdbc;
    private final QuestionRows rows;

    QuestionCatalog(JdbcClient jdbc, QuestionRows rows) {
        this.jdbc = jdbc;
        this.rows = rows;
    }

    public Question get(UUID id) {
        return jdbc.sql("SELECT * FROM question WHERE id = :id")
                .param("id", id)
                .query(rows::map)
                .optional()
                .orElseThrow(() -> new NotFoundException("Soru", id));
    }

    public List<Question> findAll(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM question WHERE id IN (:ids)")
                .param("ids", ids)
                .query(rows::map)
                .list();
    }

    /** Soru hâlâ doğrulama bekliyorsa döner. */
    public Optional<Question> findDraft(UUID id) {
        return jdbc.sql("SELECT * FROM question WHERE id = :id AND status = 'DRAFT'")
                .param("id", id)
                .query(rows::map)
                .optional();
    }

    public TopicInfo topicInfo(UUID topicId) {
        return jdbc.sql("""
                SELECT t.id, f.name AS field_name, t.name AS topic_name
                  FROM topic t JOIN field f ON f.id = t.field_id
                 WHERE t.id = :id
                """)
                .param("id", topicId)
                .query((rs, n) -> new TopicInfo(rs.getObject("id", UUID.class),
                        rs.getString("field_name"), rs.getString("topic_name")))
                .optional()
                .orElseThrow(() -> new NotFoundException("Konu", topicId));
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
}
