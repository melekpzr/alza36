package com.hatirla.learning;

import java.util.UUID;

/**
 * Seviye testinin bir konu için sonucu.
 *
 * @param assessed false ise konuda henüz soru yoktu; varsayılan seviye verildi
 */
public record TopicLevel(UUID topicId, String topicName, int level, boolean assessed) {
}
