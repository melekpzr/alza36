package com.alza36.model.learning;

import com.alza36.model.catalog.QuestionType;

import java.util.List;
import java.util.UUID;

/** The placement quiz. Empty means there are no topics (or no questions in them) to test. */
public record PlacementQuiz(List<Question> questions) {

    /** A question in the quiz. Difficulty and correct answer are not sent to the client. */
    public record Question(UUID id, UUID topicId, String topicName, QuestionType type, String prompt,
                           List<String> options) {}
}
