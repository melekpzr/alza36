package com.alza36.model.learning;

import com.alza36.model.catalog.Question;

import java.time.LocalDate;

/** Result of an answer. Returned in the same shape after answering and when the day's set is reloaded. */
public record AnswerResult(boolean correct, String givenAnswer, String correctAnswer, String explanation,
                           LocalDate nextReview) {

    public static AnswerResult of(Question question, String givenAnswer, boolean correct, LocalDate nextReview) {
        return new AnswerResult(correct, givenAnswer, question.correctAnswer(), question.explanation(), nextReview);
    }
}
