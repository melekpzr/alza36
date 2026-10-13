package com.hatirla.generation;

import com.hatirla.learning.QuestionPoolLow;
import com.hatirla.shared.messaging.RabbitTopology;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Köprü: uygulama içi olay (Modulith) → RabbitMQ iş kuyruğu.
 *
 * <p>{@code @ApplicationModuleListener}, olayı yayınlayan transaction commit olduktan
 * sonra çalışır ve olay outbox tablosunda tutulur. Rabbit'e gönderim başarısız olursa
 * olay "tamamlanmamış" kalır ve yeniden başlatmada tekrar denenir; mesaj kaybolmaz.
 */
@Component
class GenerationRequests {

    static final int BATCH_SIZE = 10;

    private final RabbitTemplate rabbit;

    GenerationRequests(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @ApplicationModuleListener
    void on(QuestionPoolLow event) {
        rabbit.convertAndSend(RabbitTopology.JOBS_EXCHANGE, RabbitTopology.QUESTION_GENERATE,
                new GenerateQuestions(event.topicId(), BATCH_SIZE));
    }
}
