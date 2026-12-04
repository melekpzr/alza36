package com.alza36.model.catalog;

import java.util.List;
import java.util.UUID;

/**
 * Published inside the deleting transaction, before the catalog removes questions (and, depending on the scope,
 * topics and the field). Each feature listens synchronously and removes its own rows that reference them, so
 * nothing is left dangling and a failure anywhere rolls the whole change back.
 *
 * @param fieldId  the field the topics belong to
 * @param topicIds every topic concerned
 */
public record TopicContentDeleting(UUID fieldId, List<UUID> topicIds, Scope scope) {

    /** What goes: always the topics' questions and everything about them; then possibly the topics and the field. */
    public enum Scope {
        /** The topic stays (it is being replaced by another subject); its questions and history go. */
        QUESTIONS,
        /** The topics go too, and with them every user's selection of them. */
        TOPICS,
        /** The whole field goes. */
        FIELD
    }

    public TopicContentDeleting {
        topicIds = List.copyOf(topicIds);
    }

    public boolean topicsGo() {
        return scope != Scope.QUESTIONS;
    }

    public boolean fieldGoes() {
        return scope == Scope.FIELD;
    }
}
