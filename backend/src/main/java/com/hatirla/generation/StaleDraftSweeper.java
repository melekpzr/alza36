package com.hatirla.generation;

import com.hatirla.catalog.QuestionLifecycle;
import com.hatirla.shared.messaging.JobPublisher;
import com.hatirla.shared.messaging.RabbitTopology;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Güvenlik ağı: taslak kaydedildi ama doğrulama mesajı kuyruğa ulaşamadıysa
 * (ör. tam o anda bağlantı koptu) soru sonsuza dek taslak kalmasın.
 * Saatte bir, 30 dakikadan eski taslakları yeniden kuyruğa koyar. Doğrulama
 * idempotent olduğu için aynı soru iki kez gelse de sorun olmaz.
 *
 * <p>Bir günü aşan taslaklar ise reddedilir; böylece sürekli hata veren bir soru
 * her saat yeniden LLM'e gidip maliyet yaratmaz.
 */
@Component
class StaleDraftSweeper {

    static final int REQUEUE_AFTER_MINUTES = 30;
    static final int EXPIRE_AFTER_HOURS = 24;
    static final int BATCH = 200;

    private final QuestionLifecycle lifecycle;
    private final JobPublisher jobs;

    StaleDraftSweeper(QuestionLifecycle lifecycle, JobPublisher jobs) {
        this.lifecycle = lifecycle;
        this.jobs = jobs;
    }

    @Scheduled(cron = "0 7 * * * *")
    void sweep() {
        lifecycle.expireDrafts(EXPIRE_AFTER_HOURS);
        lifecycle.staleDrafts(REQUEUE_AFTER_MINUTES, BATCH)
                .forEach(id -> jobs.publish(RabbitTopology.QUESTION_VERIFY, new VerifyQuestion(id)));
    }
}
