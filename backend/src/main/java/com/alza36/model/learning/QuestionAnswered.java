package com.alza36.model.learning;

import java.time.LocalDate;
import java.util.UUID;

/** Published when a user answers a question (for statistics, badges, etc.). */
public record QuestionAnswered(UUID userId, UUID questionId, boolean correct, int quality, LocalDate nextDue) {
}
