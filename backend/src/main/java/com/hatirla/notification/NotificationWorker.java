package com.hatirla.notification;

import com.hatirla.learning.DailySet;
import com.hatirla.learning.DailySetService;
import com.hatirla.shared.messaging.RabbitTopology;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Tüketici: setin hazır olduğundan emin olur (idempotent) ve push gönderir.
 * Seti burada önceden hazırlamak, kullanıcı bildirime tıkladığında sayfanın
 * anında açılmasını sağlar.
 */
@Component
class NotificationWorker {

    private final DailySetService dailySets;
    private final NotificationRepository repository;
    private final PushSender pushSender;

    NotificationWorker(DailySetService dailySets, NotificationRepository repository, PushSender pushSender) {
        this.dailySets = dailySets;
        this.repository = repository;
        this.pushSender = pushSender;
    }

    @RabbitListener(queues = RabbitTopology.NOTIFICATION_SEND)
    void handle(SendDailyNotification job) {
        DailySet set = dailySets.getOrCreate(job.userId(), job.localDate());
        if (set.questions().isEmpty()) {
            return; // Gösterecek soru yoksa rahatsız etme
        }
        String body = set.questions().size() + " soru seni bekliyor, yaklaşık 3 dakika.";
        repository.subscriptions(job.userId())
                .forEach(sub -> pushSender.send(sub, "Günün soruları hazır", body, "/today"));
    }
}
