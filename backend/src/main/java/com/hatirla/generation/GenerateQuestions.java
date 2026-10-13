package com.hatirla.generation;

import java.util.UUID;

/** RabbitMQ "question.generate" kuyruğuna giden iş mesajı. */
public record GenerateQuestions(UUID topicId, int count) {
}
