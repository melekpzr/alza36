package com.hatirla.notification;

import com.hatirla.shared.messaging.JobPublisher;
import com.hatirla.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Üretici: 15 dakikada bir, bildirim saati gelen her (kullanıcı, alan) için kuyruğa bir iş
 * bırakır. Her alanın kendi saati ve kendi bildirimi vardır. Asıl gönderimi worker'lar yapar; böylece 08:00'deki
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
    private final JobPublisher jobs;

    NotificationScheduler(NotificationRepository repository, JobPublisher jobs) {
        this.repository = repository;
        this.jobs = jobs;
    }

    @Scheduled(cron = "${hatirla.notification.cron}")
    void enqueueDueNotifications() {
        var due = repository.fieldsToNotify(WINDOW_MINUTES);
        due.forEach(d -> jobs.publish(RabbitTopology.NOTIFICATION_SEND,
                new SendDailyNotification(d.userId(), d.fieldId(), d.localDate())));
        if (!due.isEmpty()) {
            log.info("{} alan bildirimi kuyruğa eklendi", due.size());
        }
    }
}
