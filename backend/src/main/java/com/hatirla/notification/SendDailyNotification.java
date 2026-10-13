package com.hatirla.notification;

import java.time.LocalDate;
import java.util.UUID;

/** RabbitMQ "notification.send" kuyruğuna giden iş: bir kullanıcıya günün bildirimi. */
public record SendDailyNotification(UUID userId, LocalDate localDate) {
}
