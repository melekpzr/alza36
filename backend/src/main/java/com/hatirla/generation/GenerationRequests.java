package com.hatirla.generation;

import com.hatirla.catalog.TopicGenerationLock;
import com.hatirla.learning.QuestionPoolLow;
import com.hatirla.shared.messaging.JobPublisher;
import com.hatirla.shared.messaging.RabbitTopology;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Köprü: uygulama içi olay (Modulith) → iş kuyruğu.
 *
 * <p>{@code @ApplicationModuleListener} kendi transaction'ında çalışır. Konu kilidini almak
 * ve işi kuyruğa bırakmak aynı transaction'da: gönderim başarısız olursa kilit de geri
 * alınır, olay outbox'ta "tamamlanmamış" kalır ve yeniden denenir.
 */
@Component
class GenerationRequests {

    /** Aynı konu için iki üretim isteği arasında en az bu kadar dakika olsun. */
    static final int COOLDOWN_MINUTES = 30;

    private final TopicGenerationLock lock;
    private final JobPublisher jobs;
    private final GenerationProperties properties;

    GenerationRequests(TopicGenerationLock lock, JobPublisher jobs, GenerationProperties properties) {
        this.lock = lock;
        this.jobs = jobs;
        this.properties = properties;
    }

    @ApplicationModuleListener
    void on(QuestionPoolLow event) {
        if (lock.tryAcquire(event.topicId(), COOLDOWN_MINUTES)) {
            jobs.publish(RabbitTopology.QUESTION_GENERATE,
                    new GenerateQuestions(event.topicId(), properties.questionsPerBatch()));
        }
    }
}
