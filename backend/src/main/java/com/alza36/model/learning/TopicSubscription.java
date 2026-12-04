package com.alza36.model.learning;

import java.util.UUID;

/** A topic the user selected. {@code placed} false means it is waiting for the placement quiz. */
public record TopicSubscription(UUID topicId, int level, boolean placed) {
}
