package com.hatirla.generation;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionCatalog;
import com.hatirla.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** "question.verify" kuyruğunu tüketir. Idempotent: soru artık taslak değilse hiçbir şey yapmaz. */
@Component
class VerificationWorker {

    private static final Logger log = LoggerFactory.getLogger(VerificationWorker.class);

    private final QuestionCatalog catalog;
    private final QuestionVerifier verifier;

    VerificationWorker(QuestionCatalog catalog, QuestionVerifier verifier) {
        this.catalog = catalog;
        this.verifier = verifier;
    }

    @RabbitListener(queues = RabbitTopology.QUESTION_VERIFY)
    void handle(VerifyQuestion job) {
        Question question = catalog.findDraft(job.questionId()).orElse(null);
        if (question == null) {
            return; // Zaten doğrulanmış/reddedilmiş ya da silinmiş
        }
        Verdict verdict = verifier.verify(question);
        switch (verdict.outcome()) {
            case VERIFIED -> catalog.verify(question.id(), verdict.note());
            case REJECTED -> {
                catalog.reject(question.id(), verdict.note());
                log.info("Soru reddedildi ({}): {}", verdict.note(), question.prompt());
            }
            case SKIPPED -> { /* doğrulayıcı yok; taslak olarak bekler */ }
        }
    }
}
