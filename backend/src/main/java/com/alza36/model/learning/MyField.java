package com.alza36.model.learning;

import java.util.UUID;

/**
 * A field on the home screen.
 *
 * @param today progress of today's set if it was created; null if not opened yet
 */
public record MyField(UUID fieldId, String name, String description, int topicCount, FieldSettings settings,
                      TodayProgress today) {

    public record TodayProgress(int total, int answered) {}
}
