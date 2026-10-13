package com.hatirla.learning;

import com.hatirla.catalog.Question;

import java.time.LocalDate;

/** Bir cevabın sonucu. Hem cevap gönderince hem de günün seti yeniden yüklenince aynı biçimde döner. */
public record AnswerResult(boolean correct, String givenAnswer, String correctAnswer, String explanation,
                           LocalDate nextReview) {

    static AnswerResult of(Question question, String givenAnswer, boolean correct, LocalDate nextReview) {
        return new AnswerResult(correct, givenAnswer, question.correctAnswer(), question.explanation(), nextReview);
    }
}
