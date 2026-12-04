package com.alza36.model.learning;

import java.util.UUID;

/**
 * The placement result for one topic.
 *
 * @param assessed false if the topic had no questions yet and got the default level
 */
public record TopicLevel(UUID topicId, String topicName, int level, boolean assessed) {
}
