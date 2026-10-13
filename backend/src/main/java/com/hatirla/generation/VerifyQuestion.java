package com.hatirla.generation;

import java.util.UUID;

/** RabbitMQ "question.verify" kuyruğuna giden iş: bir taslak soruyu doğrula. */
public record VerifyQuestion(UUID questionId) {
}
