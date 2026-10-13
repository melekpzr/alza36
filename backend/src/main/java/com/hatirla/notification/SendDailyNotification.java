package com.hatirla.notification;

import java.time.LocalDate;
import java.util.UUID;

/** "notification.send" kuyruğundaki iş: bir kullanıcıya bir alanın günlük bildirimi. */
public record SendDailyNotification(UUID userId, UUID fieldId, LocalDate localDate) {
}
