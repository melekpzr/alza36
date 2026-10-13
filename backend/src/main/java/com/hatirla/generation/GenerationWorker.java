package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * "question.generate" kuyruğunu tüketir. LLM çağrısı yavaş ve hata verebilir;
 * kuyruk sayesinde kullanıcı beklemez, hatada 3 kez denenir, sonra DLQ'ya düşer.
 *
 * <p>Not: Aynı konu için kısa sürede birden çok QuestionPoolLow gelebilir.
 * Şimdilik kabul edilebilir (fazladan taslak soru); ileride konu bazlı kilit eklenecek.
 */
@Component
class GenerationWorker {

    private static final Logger log = LoggerFactory.getLogger(GenerationWorker.class);

    private final QuestionGenerator generator;
    private final QuestionCatalog catalog;

    GenerationWorker(QuestionGenerator generator, QuestionCatalog catalog) {
        this.generator = generator;
        this.catalog = catalog;
    }

    @RabbitListener(queues = RabbitTopology.QUESTION_GENERATE)
    void handle(GenerateQuestions job) {
        String topicName = catalog.topicName(job.topicId())
                .orElseThrow(() -> new IllegalArgumentException("Konu yok: " + job.topicId()));

        List<GeneratedQuestion> questions = generator.generate(topicName, job.count());
        questions.forEach(q -> catalog.saveDraft(job.topicId(), q.type(), q.difficulty(),
                q.prompt(), q.options(), q.correctAnswer(), q.explanation()));

        log.info("'{}' için {} taslak soru kaydedildi", topicName, questions.size());
    }
}
