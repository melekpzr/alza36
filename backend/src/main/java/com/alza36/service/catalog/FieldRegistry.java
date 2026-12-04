package com.alza36.service.catalog;

import com.alza36.model.catalog.CreatedField;
import com.alza36.model.catalog.FieldInfo;
import com.alza36.model.catalog.Topic;
import com.alza36.service.catalog.internal.FieldRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Creates new fields and topics. Reading is in {@link TopicDirectory}. */
@Service
public class FieldRegistry {

    private final FieldRepository fields;

    FieldRegistry(FieldRepository fields) {
        this.fields = fields;
    }

    /**
     * Creates a private field with its topics. If the user got a field with the same slug in the meantime
     * (two concurrent requests) it does nothing and returns empty; the caller then uses the existing field.
     *
     * @param topicNames their slugs must be distinct
     */
    @Transactional
    public Optional<CreatedField> create(UUID ownerId, String name, String description, List<String> topicNames) {
        FieldInfo field = new FieldInfo(UUID.randomUUID(), Slugs.of(name), name, description);
        if (!fields.insert(ownerId, field)) {
            return Optional.empty();
        }
        List<Topic> topics = topicNames.stream()
                .map(topicName -> new Topic(UUID.randomUUID(), Slugs.of(topicName), topicName))
                .toList();
        fields.insertTopics(field.id(), topics);
        return Optional.of(new CreatedField(field, topics.stream().map(Topic::id).toList()));
    }
}
