package com.hatirla.catalog;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Alanlar ve konuları: kullanıcının seçebileceği her şey. */
@Service
public class TopicDirectory {

    public record Topic(UUID id, String slug, String name) {}

    public record Field(UUID id, String slug, String name, List<Topic> topics) {}

    private record Row(UUID fieldId, String fieldSlug, String fieldName, Topic topic) {}

    private final JdbcClient jdbc;

    TopicDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Tüm alanlar, alan ve konu adına göre sıralı. */
    public List<Field> fields() {
        List<Row> rows = jdbc.sql("""
                SELECT f.id AS field_id, f.slug AS field_slug, f.name AS field_name,
                       t.id AS topic_id, t.slug AS topic_slug, t.name AS topic_name
                  FROM field f JOIN topic t ON t.field_id = f.id
                 ORDER BY f.name, t.name
                """)
                .query((rs, n) -> new Row(
                        rs.getObject("field_id", UUID.class), rs.getString("field_slug"), rs.getString("field_name"),
                        new Topic(rs.getObject("topic_id", UUID.class), rs.getString("topic_slug"), rs.getString("topic_name"))))
                .list();

        Map<UUID, Field> fields = new LinkedHashMap<>();
        for (Row row : rows) {
            fields.computeIfAbsent(row.fieldId(),
                            id -> new Field(id, row.fieldSlug(), row.fieldName(), new ArrayList<>()))
                    .topics().add(row.topic());
        }
        return fields.values().stream()
                .map(f -> new Field(f.id(), f.slug(), f.name(), List.copyOf(f.topics())))
                .toList();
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
