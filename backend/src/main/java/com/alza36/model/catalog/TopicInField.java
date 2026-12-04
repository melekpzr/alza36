package com.alza36.model.catalog;

import java.util.List;

/**
 * A topic with what is needed to judge a replacement for it.
 *
 * @param otherTopics names of the field's other topics, so the replacement does not duplicate one
 */
public record TopicInField(Topic topic, FieldInfo field, List<String> otherTopics) {

    public TopicInField {
        otherTopics = List.copyOf(otherTopics);
    }
}
