package com.alza36.service.catalog.internal;

import com.alza36.model.catalog.Field;
import com.alza36.model.catalog.FieldInfo;
import com.alza36.model.catalog.Topic;
import com.alza36.model.catalog.TopicInField;
import com.alza36.model.catalog.TopicInfo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The field and topic tables. Fields are private; user queries always require the owner (created_by). */
@Repository
public class FieldRepository {

    private static final String FIELD_COLUMNS = "SELECT id, slug, name, description FROM field";
    private static final RowMapper<FieldInfo> FIELD_INFO = (rs, n) -> new FieldInfo(
            rs.getObject("id", UUID.class), rs.getString("slug"), rs.getString("name"), rs.getString("description"));

    private record Row(FieldInfo field, Topic topic) {}

    private final JdbcClient jdbc;
    private final JdbcTemplate batch;

    FieldRepository(JdbcClient jdbc, JdbcTemplate batch) {
        this.jdbc = jdbc;
        this.batch = batch;
    }

    /** The user's fields with their topics, ordered by field and topic name. */
    public List<Field> fieldsWithTopics(UUID ownerId) {
        List<Row> rows = jdbc.sql("""
                SELECT f.id AS field_id, f.slug AS field_slug, f.name AS field_name, f.description,
                       t.id AS topic_id, t.slug AS topic_slug, t.name AS topic_name
                  FROM field f JOIN topic t ON t.field_id = f.id
                 WHERE f.created_by = :owner
                 ORDER BY f.name, t.name
                """)
                .param("owner", ownerId)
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

    public Optional<FieldInfo> find(UUID fieldId) {
        return jdbc.sql(FIELD_COLUMNS + " WHERE id = :id")
                .param("id", fieldId)
                .query(FIELD_INFO)
                .optional();
    }

    public Optional<FieldInfo> findBySlug(UUID ownerId, String slug) {
        return jdbc.sql(FIELD_COLUMNS + " WHERE created_by = :owner AND slug = :slug")
                .param("owner", ownerId).param("slug", slug)
                .query(FIELD_INFO)
                .optional();
    }

    /** Letter case is ignored. */
    public Optional<FieldInfo> findByName(UUID ownerId, String name) {
        return jdbc.sql(FIELD_COLUMNS + " WHERE created_by = :owner AND lower(name) = lower(:name)")
                .param("owner", ownerId).param("name", name)
                .query(FIELD_INFO)
                .optional();
    }

    public int countOwned(UUID ownerId) {
        return jdbc.sql("SELECT count(*) FROM field WHERE created_by = :owner")
                .param("owner", ownerId)
                .query(Integer.class)
                .single();
    }

    public List<String> names(UUID ownerId) {
        return jdbc.sql("SELECT name FROM field WHERE created_by = :owner ORDER BY name")
                .param("owner", ownerId)
                .query(String.class)
                .list();
    }

    /** Inserts the field; does nothing and returns false if the user already has a field with the same slug. */
    public boolean insert(UUID ownerId, FieldInfo field) {
        return jdbc.sql("""
                INSERT INTO field (id, slug, name, description, created_by)
                VALUES (:id, :slug, :name, :description, :by)
                ON CONFLICT (created_by, slug) DO NOTHING
                """)
                .param("id", field.id()).param("slug", field.slug()).param("name", field.name())
                .param("description", field.description()).param("by", ownerId)
                .update() == 1;
    }

    public void insertTopics(UUID fieldId, List<Topic> topics) {
        batch.batchUpdate("INSERT INTO topic (id, field_id, slug, name) VALUES (?, ?, ?, ?)",
                topics.stream().map(t -> new Object[]{t.id(), fieldId, t.slug(), t.name()}).toList());
    }

    public List<UUID> topicIds(UUID fieldId) {
        return jdbc.sql("SELECT id FROM topic WHERE field_id = :f")
                .param("f", fieldId)
                .query(UUID.class)
                .list();
    }

    /** The given ids that exist and belong to the user's fields. */
    public List<UUID> ownedTopics(UUID ownerId, Collection<UUID> topicIds) {
        if (topicIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                SELECT t.id FROM topic t JOIN field f ON f.id = t.field_id
                 WHERE t.id IN (:ids) AND f.created_by = :owner
                """)
                .param("ids", topicIds).param("owner", ownerId)
                .query(UUID.class)
                .list();
    }

    /** Topic names, ordered by name. */
    public Map<UUID, String> topicNames(Collection<UUID> topicIds) {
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

    /** The owner of the topic's field; empty if the topic was deleted. */
    public Optional<UUID> ownerOfTopic(UUID topicId) {
        return jdbc.sql("SELECT f.created_by FROM topic t JOIN field f ON f.id = t.field_id WHERE t.id = :id")
                .param("id", topicId)
                .query(UUID.class)
                .optional();
    }

    /** Atomically stamps the topic's last generation request; false if one was made within {@code cooldownMinutes}. */
    public boolean markGenerationRequested(UUID topicId, int cooldownMinutes) {
        return jdbc.sql("""
                UPDATE topic SET last_generation_requested_at = now()
                 WHERE id = :id
                   AND (last_generation_requested_at IS NULL
                        OR last_generation_requested_at < now() - make_interval(mins => :cd))
                """)
                .param("id", topicId).param("cd", cooldownMinutes)
                .update() == 1;
    }

    /** The user's field, if they own it. */
    public Optional<FieldInfo> findOwned(UUID ownerId, UUID fieldId) {
        return jdbc.sql(FIELD_COLUMNS + " WHERE id = :id AND created_by = :owner")
                .param("id", fieldId).param("owner", ownerId)
                .query(FIELD_INFO)
                .optional();
    }

    /** The field of a topic in one of the user's fields. */
    public Optional<UUID> fieldOfOwnedTopic(UUID ownerId, UUID topicId) {
        return jdbc.sql("""
                SELECT t.field_id FROM topic t JOIN field f ON f.id = t.field_id
                 WHERE t.id = :id AND f.created_by = :owner
                """)
                .param("id", topicId).param("owner", ownerId)
                .query(UUID.class)
                .optional();
    }

    /**
     * Renames the topic (name and slug) and clears its generation cooldown; false if another topic of the field
     * already has that slug.
     */
    public boolean renameTopic(UUID topicId, String slug, String name) {
        return jdbc.sql("""
                UPDATE topic SET slug = :slug, name = :name, last_generation_requested_at = NULL
                 WHERE id = :id
                   AND NOT EXISTS (SELECT 1 FROM topic other
                                    WHERE other.field_id = topic.field_id AND other.slug = :slug AND other.id <> :id)
                """)
                .param("id", topicId).param("slug", slug).param("name", name)
                .update() == 1;
    }

    public Optional<Topic> topic(UUID topicId) {
        return jdbc.sql("SELECT id, slug, name FROM topic WHERE id = :id")
                .param("id", topicId)
                .query((rs, n) -> new Topic(rs.getObject("id", UUID.class), rs.getString("slug"), rs.getString("name")))
                .optional();
    }

    /** The topic with its field and the names of the field's other topics, if the topic is in one of the user's fields. */
    public Optional<TopicInField> topicInField(UUID ownerId, UUID topicId) {
        return fieldOfOwnedTopic(ownerId, topicId).flatMap(fieldId -> find(fieldId).flatMap(field -> {
            List<Topic> topics = jdbc.sql("SELECT id, slug, name FROM topic WHERE field_id = :f ORDER BY name")
                    .param("f", fieldId)
                    .query((rs, n) -> new Topic(rs.getObject("id", UUID.class), rs.getString("slug"), rs.getString("name")))
                    .list();
            return topics.stream().filter(t -> t.id().equals(topicId)).findFirst()
                    .map(topic -> new TopicInField(topic, field,
                            topics.stream().filter(t -> !t.id().equals(topicId)).map(Topic::name).toList()));
        }));
    }

    public void deleteTopics(Collection<UUID> topicIds) {
        if (topicIds.isEmpty()) {
            return;
        }
        jdbc.sql("DELETE FROM topic WHERE id IN (:ids)")
                .param("ids", topicIds)
                .update();
    }

    public void deleteField(UUID fieldId) {
        jdbc.sql("DELETE FROM field WHERE id = :id")
                .param("id", fieldId)
                .update();
    }
}
