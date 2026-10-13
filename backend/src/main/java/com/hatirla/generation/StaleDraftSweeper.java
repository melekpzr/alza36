package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.shared.messaging.RabbitTopology;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Güvenlik ağı: taslak kaydedildi ama doğrulama mesajı Rabbit'e ulaşamadıysa
 * (ör. tam o anda bağlantı koptu) soru sonsuza dek taslak kalmasın.
 * Saatte bir, 30 dakikadan eski taslakları yeniden kuyruğa koyar. Doğrulama
 * idempotent olduğu için aynı soru iki kez gelse de sorun olmaz.
 *
 * <p>Bir günü aşan taslaklar ise reddedilir; böylece sürekli hata veren bir soru
 * her saat yeniden LLM'e gidip maliyet yaratmaz.
 */
@Component
class StaleDraftSweeper {

    private final QuestionCatalog catalog;
    private final RabbitTemplate rabbit;

    StaleDraftSweeper(QuestionCatalog catalog, RabbitTemplate rabbit) {
        this.catalog = catalog;
        this.rabbit = rabbit;
    }

    @Scheduled(cron = "0 7 * * * *")
    void requeueStaleDrafts() {
        catalog.expireDrafts(24);
        catalog.staleDrafts(30, 200).forEach(id -> rabbit.convertAndSend(
                RabbitTopology.JOBS_EXCHANGE, RabbitTopology.QUESTION_VERIFY, new VerifyQuestion(id)));
    }
}
