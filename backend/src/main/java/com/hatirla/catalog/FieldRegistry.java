package com.hatirla.catalog;

import com.hatirla.catalog.TopicDirectory.FieldInfo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Yeni alan ve konular oluşturur. Okuma {@link TopicDirectory}'de. */
@Service
public class FieldRegistry {

    public record CreatedField(FieldInfo field, List<UUID> topicIds) {}

    private final JdbcClient jdbc;

    FieldRegistry(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Alanı ve konularını oluşturur. Aynı kısa adla bir alan bu arada oluşturulduysa
     * (eşzamanlı iki istek) hiçbir şey yapmaz ve boş döner; çağıran mevcut alanı kullanır.
     *
     * @param topicNames kısa adları birbirinden farklı olmalı
     */
    @Transactional
    public Optional<CreatedField> create(String name, String description, UUID createdBy, List<String> topicNames) {
        UUID fieldId = UUID.randomUUID();
        String slug = Slugs.of(name);
        int inserted = jdbc.sql("""
                INSERT INTO field (id, slug, name, description, created_by)
                VALUES (:id, :slug, :name, :description, :by)
                ON CONFLICT (slug) DO NOTHING
                """)
                .param("id", fieldId).param("slug", slug).param("name", name)
                .param("description", description).param("by", createdBy)
                .update();
        if (inserted == 0) {
            return Optional.empty();
        }
        List<UUID> topicIds = new ArrayList<>();
        for (String topicName : topicNames) {
            UUID topicId = UUID.randomUUID();
            jdbc.sql("INSERT INTO topic (id, field_id, slug, name) VALUES (:id, :f, :slug, :name)")
                    .param("id", topicId).param("f", fieldId).param("slug", Slugs.of(topicName)).param("name", topicName)
                    .update();
            topicIds.add(topicId);
        }
        return Optional.of(new CreatedField(new FieldInfo(fieldId, slug, name, description), List.copyOf(topicIds)));
    }
}
