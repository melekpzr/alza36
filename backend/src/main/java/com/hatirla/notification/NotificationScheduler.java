package com.hatirla.notification;

import com.hatirla.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Üretici: 15 dakikada bir bildirim saati gelen kullanıcıları bulur ve her biri için
 * kuyruğa bir iş bırakır. Asıl gönderimi worker'lar yapar; böylece 08:00'deki
 * binlerce gönderim tek bir thread'i kilitlemez ve worker sayısı artırılarak ölçeklenir.
 *
 * <p>Not: Birden fazla uygulama örneği çalışırsa bu iş her örnekte tetiklenir.
 * O aşamada ShedLock eklenecek. Worker tarafı zaten idempotent (aynı günün seti tek).
 */
@Component
class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);
    private static final int WINDOW_MINUTES = 15;

    private final NotificationRepository repository;
    private final RabbitTemplate rabbit;

    NotificationScheduler(NotificationRepository repository, RabbitTemplate rabbit) {
        this.repository = repository;
        this.rabbit = rabbit;
    }

    @Scheduled(cron = "${hatirla.notification.cron}")
    void enqueueDueNotifications() {
        var users = repository.usersToNotify(WINDOW_MINUTES);
        users.forEach(u -> rabbit.convertAndSend(RabbitTopology.JOBS_EXCHANGE,
                RabbitTopology.NOTIFICATION_SEND, new SendDailyNotification(u.userId(), u.localDate())));
        if (!users.isEmpty()) {
            log.info("{} kullanıcı için bildirim kuyruğa eklendi", users.size());
        }
    }
}
