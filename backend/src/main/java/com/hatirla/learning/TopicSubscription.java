package com.hatirla.learning;

import java.util.UUID;

/** Kullanıcının seçtiği bir konu. {@code placed} false ise seviye testi bekliyor. */
public record TopicSubscription(UUID topicId, int level, boolean placed) {
}
