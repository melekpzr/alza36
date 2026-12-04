package com.alza36.model.notification;

import java.time.LocalDate;
import java.util.UUID;

/** Job on the "notification.send" queue: one field's daily notification for one user. */
public record SendDailyNotification(UUID userId, UUID fieldId, LocalDate localDate) {
}
