package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.catalog.QuestionCatalog.TopicInfo;
import com.hatirla.catalog.QuestionDraft;
import com.hatirla.catalog.QuestionLifecycle;
import com.hatirla.shared.messaging.JobPublisher;
import com.hatirla.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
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
    private final QuestionLifecycle lifecycle;
    private final JobPublisher jobs;
    private final Random random = new SecureRandom();

    GenerationWorker(QuestionGenerator generator, QuestionCatalog catalog, QuestionLifecycle lifecycle,
                     JobPublisher jobs) {
        this.generator = generator;
        this.catalog = catalog;
        this.lifecycle = lifecycle;
        this.jobs = jobs;
    }

    @RabbitListener(queues = RabbitTopology.QUESTION_GENERATE)
    void handle(GenerateQuestions job) {
        TopicInfo topic = catalog.topicInfo(job.topicId());
        List<QuestionDraft> generated = generator.generate(
                topic, job.count(), catalog.recentPrompts(job.topicId(), AVOID_PROMPT_LIMIT));

        long queued = generated.stream().filter(draft -> saveForVerification(job.topicId(), draft)).count();
        log.info("'{}': {} soru üretildi, {} taslak doğrulamaya gönderildi", topic.topicName(), generated.size(), queued);
    }

    /** Yapısal kontrolden geçen taslağı kaydeder ve doğrulama kuyruğuna bırakır. */
    private boolean saveForVerification(UUID topicId, QuestionDraft draft) {
        List<String> problems = QuestionValidator.problems(draft);
        if (!problems.isEmpty()) {
            log.warn("Yapısal kontrolden geçemeyen soru atlandı: {} | {}", problems, draft == null ? null : draft.prompt());
            return false;
        }
        UUID id = lifecycle.saveDraft(topicId, QuestionValidator.normalize(draft, random));
        jobs.publish(RabbitTopology.QUESTION_VERIFY, new VerifyQuestion(id));
        return true;
    }
}
