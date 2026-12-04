package com.alza36.service.generation;

import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.TopicInfo;
import com.alza36.model.credit.AiPurpose;
import com.alza36.model.generation.GenerateQuestions;
import com.alza36.model.generation.VerifyQuestion;
import com.alza36.service.catalog.QuestionCatalog;
import com.alza36.service.catalog.QuestionLifecycle;
import com.alza36.service.credit.CreditService;
import com.alza36.shared.message.LogMessage;
import com.alza36.shared.messaging.JobPublisher;
import com.alza36.shared.messaging.RabbitTopology;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Consumes the "question.generate" queue:
 * asks the LLM for questions → structural check → saves the valid ones as DRAFT → queues a verification job each.
 * The cost is charged to the field's owner; an owner without credits left gets no new questions.
 *
 * <p>Generation and verification use separate queues: if verification fails only that question is retried,
 * not the expensive generation call.
 */
@Component
class GenerationWorker {

    private static final Logger log = LoggerFactory.getLogger(GenerationWorker.class);
    private static final int AVOID_PROMPT_LIMIT = 40;

    private final QuestionGenerator generator;
    private final QuestionCatalog catalog;
    private final QuestionLifecycle lifecycle;
    private final JobPublisher jobs;
    private final CreditService credits;
    private final Random random = new SecureRandom();

    GenerationWorker(QuestionGenerator generator, QuestionCatalog catalog, QuestionLifecycle lifecycle,
                     JobPublisher jobs, CreditService credits) {
        this.generator = generator;
        this.catalog = catalog;
        this.lifecycle = lifecycle;
        this.jobs = jobs;
        this.credits = credits;
    }

    @RabbitListener(queues = RabbitTopology.QUESTION_GENERATE)
    void handle(GenerateQuestions job) {
        Optional<TopicInfo> found = catalog.findTopicInfo(job.topicId());
        Optional<UUID> owner = catalog.topicOwner(job.topicId());
        if (found.isEmpty() || owner.isEmpty()) {
            log.info(LogMessage.GENERATION_TOPIC_GONE.pattern(), job.topicId());
            return;
        }
        UUID payer = owner.get();
        // Checked here too: jobs queued before the credits ran out must not spend more
        if (!credits.hasCredits(payer)) {
            log.info(LogMessage.GENERATION_SKIPPED_NO_CREDITS.pattern(), payer, job.topicId());
            return;
        }
        TopicInfo topic = found.get();
        List<String> avoid = catalog.recentPrompts(job.topicId(), AVOID_PROMPT_LIMIT);
        List<QuestionDraft> generated = credits.charge(payer, AiPurpose.QUESTION_GENERATION,
                () -> generator.generate(topic, job.count(), avoid));
        // The topic may have been deleted during the (slow) LLM call; its drafts would have nowhere to go
        if (catalog.findTopicInfo(job.topicId()).isEmpty()) {
            log.info(LogMessage.GENERATION_TOPIC_GONE.pattern(), job.topicId());
            return;
        }

        long queued = generated.stream().filter(draft -> saveForVerification(job.topicId(), draft)).count();
        log.info(LogMessage.QUESTIONS_GENERATED.pattern(), topic.topicName(), generated.size(), queued);
    }

    /** Saves a draft that passed the structural check and queues its verification. */
    private boolean saveForVerification(UUID topicId, QuestionDraft draft) {
        List<String> problems = QuestionValidator.problems(draft);
        if (!problems.isEmpty()) {
            log.warn(LogMessage.DRAFT_FAILED_STRUCTURE.pattern(), problems, draft == null ? null : draft.prompt());
            return false;
        }
        UUID id = lifecycle.saveDraft(topicId, QuestionValidator.normalize(draft, random));
        jobs.publish(RabbitTopology.QUESTION_VERIFY, new VerifyQuestion(id));
        return true;
    }
}
