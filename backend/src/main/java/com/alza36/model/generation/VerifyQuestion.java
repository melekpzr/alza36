package com.alza36.model.generation;

import java.util.UUID;

/** Job for the RabbitMQ "question.verify" queue: verify one draft question. */
public record VerifyQuestion(UUID questionId) {
}
