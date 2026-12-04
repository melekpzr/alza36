package com.alza36.service.generation;

import com.alza36.model.generation.GenerateQuestions;
import com.alza36.model.learning.QuestionPoolLow;
import com.alza36.service.catalog.TopicGenerationLock;
import com.alza36.shared.messaging.JobPublisher;
import com.alza36.shared.messaging.RabbitTopology;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Bridge: in-application event (Modulith) → job queue.
 *
 * <p>{@code @ApplicationModuleListener} runs in its own transaction. Taking the topic lock and queueing the job
 * happen in the same transaction: if sending fails the lock is rolled back too, the event stays "incomplete" in
 * the outbox and is retried.
 */
@Component
class GenerationRequests {

    /** Minimum minutes between two generation requests for the same topic. */
    private static final int COOLDOWN_MINUTES = 30;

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
