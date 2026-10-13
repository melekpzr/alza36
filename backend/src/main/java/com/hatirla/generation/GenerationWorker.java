package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.catalog.QuestionCatalog.TopicInfo;
import com.hatirla.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * "question.generate" kuyruğunu tüketir:
 * LLM'den soru ister → yapısal kontrol → geçenleri DRAFT kaydeder → her biri için doğrulama işi bırakır.
 *
 * <p>Üretim ve doğrulama ayrı kuyruklarda: doğrulama başarısız olursa yalnızca o soru yeniden
 * denenir, pahalı üretim çağrısı tekrarlanmaz.
 */
@Component
class GenerationWorker {

    private static final Logger log = LoggerFactory.getLogger(GenerationWorker.class);
    private static final int AVOID_PROMPT_LIMIT = 40;

    private final QuestionGenerator generator;
    private final QuestionCatalog catalog;
    private final RabbitTemplate rabbit;
    private final Random random = new SecureRandom();

    GenerationWorker(QuestionGenerator generator, QuestionCatalog catalog, RabbitTemplate rabbit) {
        this.generator = generator;
        this.catalog = catalog;
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = RabbitTopology.QUESTION_GENERATE)
    void handle(GenerateQuestions job) {
        TopicInfo topic = catalog.topicInfo(job.topicId())
                .orElseThrow(() -> new IllegalArgumentException("Konu yok: " + job.topicId()));

        List<GeneratedQuestion> generated = generator.generate(
                topic, job.count(), catalog.recentPrompts(job.topicId(), AVOID_PROMPT_LIMIT));

        int saved = 0;
        for (GeneratedQuestion raw : generated) {
            List<String> problems = QuestionValidator.problems(raw);
            if (!problems.isEmpty()) {
                log.warn("Yapısal kontrolden geçemeyen soru atlandı: {} | {}", problems,
                        raw == null ? null : raw.prompt());
                continue;
            }
            GeneratedQuestion q = QuestionValidator.normalize(raw, random);
            UUID id = catalog.saveDraft(job.topicId(), q.type(), q.difficulty(), q.prompt(),
                    q.options(), q.correctAnswer(), q.explanation());
            rabbit.convertAndSend(RabbitTopology.JOBS_EXCHANGE, RabbitTopology.QUESTION_VERIFY,
                    new VerifyQuestion(id));
            saved++;
        }
        log.info("'{}': {} soru üretildi, {} taslak doğrulamaya gönderildi",
                topic.topicName(), generated.size(), saved);
    }
}
