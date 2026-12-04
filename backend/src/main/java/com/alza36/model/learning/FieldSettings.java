package com.alza36.model.learning;

import java.time.LocalTime;

/** The user's settings for one field. */
public record FieldSettings(LocalTime notifyAt, boolean notificationsEnabled, int dailySize) {
}
