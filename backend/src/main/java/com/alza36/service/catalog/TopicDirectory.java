package com.alza36.service.catalog;

import com.alza36.model.catalog.Field;
import com.alza36.model.catalog.FieldInfo;
import com.alza36.model.catalog.TopicInField;
import com.alza36.service.catalog.internal.FieldRepository;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Fields and their topics. Fields are private: a user only sees the fields they created and can only select their
 * topics, so user-facing field queries always require the owner.
 */
@Service
public class TopicDirectory {

    private final FieldRepository fields;

    TopicDirectory(FieldRepository fields) {
        this.fields = fields;
    }

    /** The user's fields, ordered by field and topic name. */
    public List<Field> fields(UUID ownerId) {
        return fields.fieldsWithTopics(ownerId);
    }

    public FieldInfo field(UUID fieldId) {
        return fields.find(fieldId).orElseThrow(() -> new NotFoundException(ErrorMessage.FIELD_NOT_FOUND, fieldId));
    }

    public Optional<FieldInfo> fieldBySlug(UUID ownerId, String slug) {
        return fields.findBySlug(ownerId, slug);
    }

    /** How many fields the user owns, including ones they left. */
    public int fieldCount(UUID ownerId) {
        return fields.countOwned(ownerId);
    }

    /** The user's field names; used to ask the AI "does this field already exist?". */
    public List<String> fieldNames(UUID ownerId) {
        return fields.names(ownerId);
    }

    /** The AI returns an existing field by its exact listed name; letter case is ignored. */
    public Optional<FieldInfo> fieldByName(UUID ownerId, String name) {
        return fields.findByName(ownerId, name.trim());
    }

    /** All topic ids of a field. */
    public List<UUID> topicIdsOf(UUID fieldId) {
        return fields.topicIds(fieldId);
    }

    /** The given ids that exist and belong to the user's fields. */
    public List<UUID> ownedTopics(UUID ownerId, Collection<UUID> topicIds) {
        return fields.ownedTopics(ownerId, topicIds);
    }

    /** A topic of one of the user's fields, with its field and sibling topics. */
    public TopicInField topicInField(UUID ownerId, UUID topicId) {
        return fields.topicInField(ownerId, topicId)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.TOPIC_NOT_FOUND, topicId));
    }

    /** Topic names, ordered by name. */
    public Map<UUID, String> names(Collection<UUID> topicIds) {
        return fields.topicNames(topicIds);
    }
}
