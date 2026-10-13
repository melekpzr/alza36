package com.hatirla.learning;

import java.util.UUID;

/**
 * Ana ekrandaki bir alan.
 *
 * @param today bugünün seti oluşturulduysa ilerlemesi; henüz açılmadıysa null
 */
public record MyField(UUID fieldId, String name, String description, int topicCount, FieldSettings settings,
                      TodayProgress today) {

    public record TodayProgress(int total, int answered) {}
}
