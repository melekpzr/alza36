package com.alza36.model.learning;

import java.util.UUID;

/**
 * Published when the number of verified questions a user has not seen in a topic drops below the threshold.
 * Question generation listens to it and queues a generation job on RabbitMQ.
 */
public record QuestionPoolLow(UUID topicId, int remaining) {
}
