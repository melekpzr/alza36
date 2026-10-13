package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.learning.QuestionPoolLow;
import com.hatirla.shared.messaging.RabbitTopology;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Köprü: uygulama içi olay (Modulith) → RabbitMQ iş kuyruğu.
 *
 * <p>{@code @ApplicationModuleListener} kendi transaction'ında çalışır. Konu kilidini almak
 * ve mesajı göndermek aynı transaction'da: Rabbit'e gönderim başarısız olursa kilit de geri
 * alınır, olay outbox'ta "tamamlanmamış" kalır ve yeniden denenir.
 */
@Component
class GenerationRequests {

    /** Aynı konu için iki üretim isteği arasında en az bu kadar dakika olsun. */
    static final int COOLDOWN_MINUTES = 30;

    private final QuestionCatalog catalog;
    private final RabbitTemplate rabbit;
    private final AiProperties properties;

    GenerationRequests(QuestionCatalog catalog, RabbitTemplate rabbit, AiProperties properties) {
        this.catalog = catalog;
        this.rabbit = rabbit;
        this.properties = properties;
    }

    @ApplicationModuleListener
    void on(QuestionPoolLow event) {
        if (!catalog.tryClaimGeneration(event.topicId(), COOLDOWN_MINUTES)) {
            return; // Bu konu için kısa süre önce zaten istendi
        }
        rabbit.convertAndSend(RabbitTopology.JOBS_EXCHANGE, RabbitTopology.QUESTION_GENERATE,
                new GenerateQuestions(event.topicId(), properties.questionsPerBatch()));
    }
}
