package com.alza36.service.generation;

import com.alza36.model.credit.AiPurpose;
import com.alza36.model.generation.Verdict;
import com.alza36.model.generation.VerifyQuestion;
import com.alza36.service.catalog.QuestionCatalog;
import com.alza36.service.catalog.QuestionLifecycle;
import com.alza36.service.credit.CreditService;
import com.alza36.shared.message.LogMessage;
import com.alza36.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Consumes the "question.verify" queue. Idempotent: does nothing if the question is no longer a draft.
 *
 * <p>Charged to the field's owner without a credit check: the question is already written and paid for, and an
 * unverified draft is never shown.
 */
@Component
class VerificationWorker {

    private static final Logger log = LoggerFactory.getLogger(VerificationWorker.class);

    private final QuestionCatalog catalog;
    private final QuestionLifecycle lifecycle;
    private final QuestionVerifier verifier;
    private final CreditService credits;

    VerificationWorker(QuestionCatalog catalog, QuestionLifecycle lifecycle, QuestionVerifier verifier,
                       CreditService credits) {
        this.catalog = catalog;
        this.lifecycle = lifecycle;
        this.verifier = verifier;
        this.credits = credits;
    }

    @RabbitListener(queues = RabbitTopology.QUESTION_VERIFY)
    void handle(VerifyQuestion job) {
        catalog.findDraft(job.questionId()).ifPresent(question -> {
            UUID payer = catalog.topicOwner(question.topicId()).orElse(null);
            Verdict verdict = credits.charge(payer, AiPurpose.QUESTION_VERIFICATION, () -> verifier.verify(question));
            switch (verdict.outcome()) {
                case VERIFIED -> lifecycle.verify(question.id(), verdict.note());
                case REJECTED -> {
                    lifecycle.reject(question.id(), verdict.note());
                    log.info(LogMessage.QUESTION_REJECTED.pattern(), verdict.note(), question.prompt());
                }
                case SKIPPED -> { /* no verifier; the question waits as a draft */ }
            }
        });
    }
}
