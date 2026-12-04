package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;
import com.alza36.model.notification.PushSubscription;
import com.alza36.model.notification.SendDailyNotification;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.service.learning.DailySetService;
import com.alza36.shared.message.LogMessage;
import com.alza36.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumer: sends the field's daily push. It does not create the day's set: the set, and any question generation it
 * triggers, waits until the user opens the questions, so nothing is spent on days the notification is ignored.
 *
 * <p>Send errors do not fail the job: if the queue retried, other devices would get a second notification.
 * Invalid subscriptions are deleted; temporary errors are retried naturally the next day.
 */
@Component
class NotificationWorker {

    private static final Logger log = LoggerFactory.getLogger(NotificationWorker.class);

    private final DailySetService dailySets;
    private final TopicDirectory directory;
    private final NotificationRepository repository;
    private final PushSender pushSender;

    NotificationWorker(DailySetService dailySets, TopicDirectory directory, NotificationRepository repository,
                       PushSender pushSender) {
        this.dailySets = dailySets;
        this.directory = directory;
        this.repository = repository;
        this.pushSender = pushSender;
    }

    @RabbitListener(queues = RabbitTopology.NOTIFICATION_SEND)
    void handle(SendDailyNotification job) {
        int questions = dailySets.questionCount(job.userId(), job.fieldId(), job.localDate());
        PushMessage message = DailyMessages.dailySet(job.fieldId(), directory.field(job.fieldId()).name(), questions);
        int sent = 0;
        for (PushSubscription sub : repository.subscriptions(job.userId())) {
            PushSender.Delivery delivery = pushSender.send(sub, message);
            if (delivery == PushSender.Delivery.SENT) {
                sent++;
            } else if (delivery == PushSender.Delivery.GONE) {
                repository.deleteSubscription(sub.endpoint());
                log.info(LogMessage.PUSH_SUBSCRIPTION_REMOVED.pattern(), job.userId());
            }
        }
        log.info(LogMessage.NOTIFICATION_SENT.pattern(), sent, job.userId(), job.fieldId());
    }
}
