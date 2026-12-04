package com.alza36.model.generation;

import java.util.UUID;

/** Job message for the RabbitMQ "question.generate" queue. */
public record GenerateQuestions(UUID topicId, int count) {
}
