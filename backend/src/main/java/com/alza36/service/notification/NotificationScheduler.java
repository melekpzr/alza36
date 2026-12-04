package com.alza36.service.notification;

import com.alza36.model.notification.SendDailyNotification;
import com.alza36.shared.message.LogMessage;
import com.alza36.shared.messaging.JobPublisher;
import com.alza36.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Producer: every few minutes (alza36.notification.interval-minutes), queues a job for every (user, field) whose
 * notification time has come. Each field has its own time and its own notification.
 * Workers do the actual sending, so thousands of sends at 08:00 do not block a single thread and scaling is a
 * matter of adding workers.
 *
 * <p>Run frequency and query window come from the same setting: every notification time falls into exactly one
 * window, never skipped and never sent twice. The interval must divide 60 so windows align with the hour.
 *
 * <p>Note: with several application instances this job fires on each of them.
 * ShedLock will be added at that point. Workers are already idempotent (one set per day).
 */
@Component
class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);
    private static final int MINUTES_PER_HOUR = 60;
    private static final String INTERVAL_PROPERTY = "${alza36.notification.interval-minutes}";
    private static final String CRON = "0 */" + INTERVAL_PROPERTY + " * * * *";

    private final NotificationRepository repository;
    private final JobPublisher jobs;
    private final int intervalMinutes;

    NotificationScheduler(NotificationRepository repository, JobPublisher jobs,
                          @Value(INTERVAL_PROPERTY) int intervalMinutes) {
        if (intervalMinutes <= 0 || MINUTES_PER_HOUR % intervalMinutes != 0) {
            throw new IllegalStateException(LogMessage.NOTIFICATION_INTERVAL_INVALID.format(intervalMinutes));
        }
        this.repository = repository;
        this.jobs = jobs;
        this.intervalMinutes = intervalMinutes;
    }

    @Scheduled(cron = CRON)
    void enqueueDueNotifications() {
        var due = repository.fieldsToNotify(intervalMinutes);
        due.forEach(d -> jobs.publish(RabbitTopology.NOTIFICATION_SEND,
                new SendDailyNotification(d.userId(), d.fieldId(), d.localDate())));
        if (!due.isEmpty()) {
            log.info(LogMessage.NOTIFICATIONS_QUEUED.pattern(), due.size());
        }
    }
}
