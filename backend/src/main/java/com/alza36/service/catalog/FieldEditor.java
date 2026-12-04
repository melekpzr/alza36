package com.alza36.service.catalog;

import com.alza36.model.catalog.Topic;
import com.alza36.model.catalog.TopicContentDeleting;
import com.alza36.model.catalog.TopicContentDeleting.Scope;
import com.alza36.service.catalog.internal.FieldRepository;
import com.alza36.service.catalog.internal.QuestionRepository;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Changes to the user's own fields: deleting a field, deleting a topic, replacing a topic with another subject.
 * Everything that hangs off the questions (answers, reviews, explanations; selections when topics go) is removed by
 * the other features when {@link TopicContentDeleting} is published, all in one transaction.
 */
@Service
public class FieldEditor {

    private final FieldRepository fields;
    private final QuestionRepository questions;
    private final ApplicationEventPublisher events;

    FieldEditor(FieldRepository fields, QuestionRepository questions, ApplicationEventPublisher events) {
        this.fields = fields;
        this.questions = questions;
        this.events = events;
    }

    /** Deletes the field with all its topics and questions; it no longer counts towards the field limit. */
    @Transactional
    public void deleteField(UUID ownerId, UUID fieldId) {
        fields.findOwned(ownerId, fieldId)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.FIELD_NOT_FOUND, fieldId));
        List<UUID> topicIds = fields.topicIds(fieldId);
        delete(new TopicContentDeleting(fieldId, topicIds, Scope.FIELD));
        fields.deleteField(fieldId);
    }

    /** Deletes one topic with its questions. The last topic stays: a field without topics would be invisible. */
    @Transactional
    public void deleteTopic(UUID ownerId, UUID topicId) {
        UUID fieldId = ownedField(ownerId, topicId);
        if (fields.topicIds(fieldId).size() <= 1) {
            throw new ConflictException(ErrorMessage.LAST_TOPIC);
        }
        delete(new TopicContentDeleting(fieldId, List.of(topicId), Scope.TOPICS));
    }

    /**
     * Turns the topic into another subject: its questions and everyone's history with them go, the selection
     * stays, and the generation cooldown is cleared so new questions can be requested at once. The caller has
     * already checked that the new subject fits the field.
     */
    @Transactional
    public Topic replaceTopic(UUID ownerId, UUID topicId, String name) {
        UUID fieldId = ownedField(ownerId, topicId);
        String trimmed = name.trim();
        if (!fields.renameTopic(topicId, Slugs.of(trimmed), trimmed)) {
            throw new ConflictException(ErrorMessage.TOPIC_NAME_TAKEN);
        }
        TopicContentDeleting deleting = new TopicContentDeleting(fieldId, List.of(topicId), Scope.QUESTIONS);
        events.publishEvent(deleting);
        questions.deleteByTopics(deleting.topicIds());
        return fields.topic(topicId).orElseThrow(() -> new NotFoundException(ErrorMessage.TOPIC_NOT_FOUND, topicId));
    }

    private UUID ownedField(UUID ownerId, UUID topicId) {
        return fields.fieldOfOwnedTopic(ownerId, topicId)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.TOPIC_NOT_FOUND, topicId));
    }

    /** Other features remove their rows first (synchronous listeners), then the catalog's own rows go. */
    private void delete(TopicContentDeleting deleting) {
        events.publishEvent(deleting);
        questions.deleteByTopics(deleting.topicIds());
        fields.deleteTopics(deleting.topicIds());
    }
}
