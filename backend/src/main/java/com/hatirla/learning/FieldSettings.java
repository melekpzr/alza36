package com.hatirla.learning;

import java.time.LocalTime;

/** Kullanıcının bir alan için ayarları. */
public record FieldSettings(LocalTime notifyAt, boolean notificationsEnabled, int dailySize) {
}
