package com.alza36.service.generation;

import com.alza36.model.generation.VerifyQuestion;
import com.alza36.service.catalog.QuestionLifecycle;
import com.alza36.shared.messaging.JobPublisher;
import com.alza36.shared.messaging.RabbitTopology;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Safety net: if a draft was saved but its verification message never reached the queue (e.g. the connection
 * dropped at that moment), the question must not stay a draft forever. Every hour, drafts older than 30 minutes
 * are queued again. Verification is idempotent, so receiving the same question twice is harmless.
 *
 * <p>Drafts older than a day are rejected, so a question that keeps failing does not cost an LLM call every hour.
 */
@Component
class StaleDraftSweeper {

    private static final int REQUEUE_AFTER_MINUTES = 30;
    private static final int EXPIRE_AFTER_HOURS = 24;
    private static final int BATCH = 200;
    /** Every hour at minute 7, away from the notification runs on the hour. */
    private static final String SWEEP_CRON = "0 7 * * * *";

    private final QuestionLifecycle lifecycle;
    private final JobPublisher jobs;

    StaleDraftSweeper(QuestionLifecycle lifecycle, JobPublisher jobs) {
        this.lifecycle = lifecycle;
        this.jobs = jobs;
    }

    @Scheduled(cron = SWEEP_CRON)
    void sweep() {
        lifecycle.expireDrafts(EXPIRE_AFTER_HOURS);
        lifecycle.staleDrafts(REQUEUE_AFTER_MINUTES, BATCH)
                .forEach(id -> jobs.publish(RabbitTopology.QUESTION_VERIFY, new VerifyQuestion(id)));
    }
}
