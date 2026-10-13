package com.hatirla.catalog;

import com.hatirla.shared.error.NotFoundException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Alanlar ve konuları: kullanıcının seçebileceği her şey. */
@Service
public class TopicDirectory {

    public record Topic(UUID id, String slug, String name) {}

    public record Field(UUID id, String slug, String name, String description, List<Topic> topics) {}

    /** Konuları olmadan alan bilgisi. */
    public record FieldInfo(UUID id, String slug, String name, String description) {}

    private record Row(FieldInfo field, Topic topic) {}

    private static final RowMapper<FieldInfo> FIELD_INFO = (rs, n) -> new FieldInfo(
            rs.getObject("id", UUID.class), rs.getString("slug"), rs.getString("name"), rs.getString("description"));

    private final JdbcClient jdbc;

    TopicDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Tüm alanlar, alan ve konu adına göre sıralı. */
    public List<Field> fields() {
        List<Row> rows = jdbc.sql("""
                SELECT f.id AS field_id, f.slug AS field_slug, f.name AS field_name, f.description,
                       t.id AS topic_id, t.slug AS topic_slug, t.name AS topic_name
                  FROM field f JOIN topic t ON t.field_id = f.id
                 ORDER BY f.name, t.name
                """)
                .query((rs, n) -> new Row(
                        new FieldInfo(rs.getObject("field_id", UUID.class), rs.getString("field_slug"),
                                rs.getString("field_name"), rs.getString("description")),
                        new Topic(rs.getObject("topic_id", UUID.class), rs.getString("topic_slug"), rs.getString("topic_name"))))
                .list();

        Map<FieldInfo, List<Topic>> byField = new LinkedHashMap<>();
        for (Row row : rows) {
            byField.computeIfAbsent(row.field(), f -> new ArrayList<>()).add(row.topic());
        }
        return byField.entrySet().stream()
                .map(e -> new Field(e.getKey().id(), e.getKey().slug(), e.getKey().name(), e.getKey().description(),
                        List.copyOf(e.getValue())))
                .toList();
    }

    public FieldInfo field(UUID fieldId) {
        return jdbc.sql("SELECT id, slug, name, description FROM field WHERE id = :id")
                .param("id", fieldId)
                .query(FIELD_INFO)
                .optional()
                .orElseThrow(() -> new NotFoundException("Alan", fieldId));
    }

    public Optional<FieldInfo> fieldBySlug(String slug) {
        return jdbc.sql("SELECT id, slug, name, description FROM field WHERE slug = :slug")
                .param("slug", slug)
                .query(FIELD_INFO)
                .optional();
    }

    /** Tüm alan adları; AI'a "bu alan zaten var mı?" diye sormak için. */
    public List<String> fieldNames() {
        return jdbc.sql("SELECT name FROM field ORDER BY name").query(String.class).list();
    }

    /** AI, mevcut bir alanı listedeki adıyla birebir döndürür; büyük/küçük harf farkı yok sayılır. */
    public Optional<FieldInfo> fieldByName(String name) {
        return jdbc.sql("SELECT id, slug, name, description FROM field WHERE lower(name) = lower(:name)")
                .param("name", name.trim())
                .query(FIELD_INFO)
                .optional();
    }

    /** Bir alanın tüm konu kimlikleri. */
    public List<UUID> topicIdsOf(UUID fieldId) {
        return jdbc.sql("SELECT id FROM topic WHERE field_id = :f")
                .param("f", fieldId)
                .query(UUID.class)
                .list();
    }

    /** Verilen kimliklerden gerçekten var olanlar. */
    public List<UUID> existing(Collection<UUID> topicIds) {
        if (topicIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT id FROM topic WHERE id IN (:ids)")
                .param("ids", topicIds)
                .query(UUID.class)
                .list();
    }

    public Map<UUID, String> names(Collection<UUID> topicIds) {
        if (topicIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, String> names = new LinkedHashMap<>();
        jdbc.sql("SELECT id, name FROM topic WHERE id IN (:ids) ORDER BY name")
                .param("ids", topicIds)
                .query((rs, n) -> Map.entry(rs.getObject("id", UUID.class), rs.getString("name")))
                .list()
                .forEach(e -> names.put(e.getKey(), e.getValue()));
        return names;
    }
}
